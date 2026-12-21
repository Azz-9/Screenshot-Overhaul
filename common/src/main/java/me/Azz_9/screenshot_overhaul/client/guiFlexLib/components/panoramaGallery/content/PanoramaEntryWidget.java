package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery.content;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.client.gui.FlexColors;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.events.input.InputEvent;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.FontStyle;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.AbstractGalleryEntryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.EntryToggleButton;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

public class PanoramaEntryWidget extends AbstractGalleryEntryWidget {

	private final @NotNull String initialName;

	// children
	private final @NotNull PanoramaThumbnailWidget thumbnailWidget;
	private final @NotNull NameWidget nameWidget;

	private final @NotNull Panorama panorama;

	public PanoramaEntryWidget(
			final @NotNull Panorama panorama,
			final @Nullable Consumer<Panorama> onThumbnailClicked,
			final @NotNull Consumer<Panorama> onDeleteRequested
	) {
		super(panorama.folder().getParentFile().toPath());
		this.initialName = panorama.folderName();
		this.panorama = panorama;

		this.thumbnailWidget = new PanoramaThumbnailWidget(panorama, onThumbnailClicked, onDeleteRequested);
		this.nameWidget = new NameWidget(Length.px(DEFAULT_NAME_HEIGHT), initialName);

		nameWidget.setValidator(PathUtils::isValidString);
		nameWidget.events().addEventListener(InputEvent.class, _ -> updateNameStyle());

		thumbnailWidget.setTopRightButton(EntryToggleButton.createFavorite(
				BUTTON_SIZE,
				favorite -> ScreenshotManager.setFavorite(panorama.pathRelativeToScreenshotDir(), favorite),
				ScreenshotManager.isFavorite(panorama.pathRelativeToScreenshotDir())
		));

		add(thumbnailWidget);
		add(nameWidget);
	}

	private void updateNameStyle() {
		boolean hasNameChanged = hasNameChanged();
		boolean nameAlreadyTaken = hasNameChanged && PathUtils.exists(getParentFolder(), getName());
		boolean invalidName = !PathUtils.isValidFileName(getName()) || nameAlreadyTaken;

		nameWidget.declaredStyle()
				.set(StyleProperties.FONT_STYLE, hasNameChanged ? FontStyle.ITALIC : FontStyle.NORMAL)
				.set(StyleProperties.MINECRAFT_COLOR, invalidName ? FlexColors.MINECRAFT_RED : TextInput.TEXT_COLOR);
		nameWidget.tooltip(nameAlreadyTaken
				? "screenshot_overhaul.gallery_widget.entry.name_already_taken"
				: null
		);
	}

	public @NotNull Panorama getPanorama() {
		return panorama;
	}

	@Override
	protected boolean hasNameChanged() {
		return !initialName.equals(getName());
	}

	@Override
	public void triggerLoad() {
		thumbnailWidget.load();
	}

	@Override
	public @NotNull String getName() {
		return nameWidget.getValue();
	}

	@Override
	public @NotNull String getPathRelativeToScreenshotDir() {
		return panorama.pathRelativeToScreenshotDir();
	}

	@Override
	public long getTimestampOrLastModified() {
		for (Screenshot screenshot : panorama.presentFaces()) {
			Long timestamp = screenshot.getMetadata().getTimestamp();
			if (timestamp != null) return timestamp;
		}
		return panorama.folder().lastModified();
	}

	@Override
	public @Nullable String getWorldName() {
		if (panorama.presentFaces().isEmpty()) return null;
		return panorama.presentFaces().getFirst().getMetadata().getWorldName();
	}

	@Override
	public @Nullable String getServerIp() {
		if (panorama.presentFaces().isEmpty()) return null;
		return panorama.presentFaces().getFirst().getMetadata().getServerIp();
	}

	@Override
	public boolean hasChanged() {
		return hasNameChanged();
	}

	@Override
	public void revertChanges() {
		nameWidget.setValue(initialName);
		updateNameStyle();
	}

	@Override
	public void commitChanges() {
		if (!hasNameChanged()) return;

		Path oldPath = panorama.folder().toPath();
		Path newPath = oldPath.resolveSibling(getName());
		try {
			Files.move(oldPath, newPath);
			// keeps the favorite state, which is indexed by path
			ScreenshotManager.changeAbsoluteFilePath(oldPath, newPath);
		} catch (IOException e) {
			ScreenshotLogger.error("Failed to rename panorama folder : {}", e.getMessage());
		}
	}
}
