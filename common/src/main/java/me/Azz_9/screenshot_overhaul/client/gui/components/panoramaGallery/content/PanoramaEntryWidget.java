package me.Azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.content;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractGalleryEntryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.EntryToggleButton;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;
import me.azz_9.flex_lib.client.FlexColors;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.flex_lib.client.event.input.InputEvent;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.FontStyle;

public class PanoramaEntryWidget extends AbstractGalleryEntryWidget {

	private final String initialName;

	// children
	private final PanoramaThumbnailWidget thumbnailWidget;
	private final NameWidget nameWidget;

	private final Panorama panorama;

	public PanoramaEntryWidget(
			final Panorama panorama,
			final @Nullable Consumer<Panorama> onThumbnailClicked,
			final Consumer<Panorama> onDeleteRequested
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
				favorite -> ScreenshotLibrary.states().setFavorite(panorama.pathRelativeToScreenshotDir(), favorite),
				ScreenshotLibrary.states().isFavorite(panorama.pathRelativeToScreenshotDir())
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
		nameWidget.setTooltip(nameAlreadyTaken
				? "screenshot_overhaul.gallery_widget.entry.name_already_taken"
				: null
		);
	}

	public Panorama getPanorama() {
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
	public String getName() {
		return nameWidget.value();
	}

	@Override
	public String getPathRelativeToScreenshotDir() {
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
			// keeps the states of the panorama and of its faces, which are indexed by path
			ScreenshotLibrary.states().changeAbsoluteFilePath(oldPath, newPath);
		} catch (IOException e) {
			ScreenshotLogger.error("Failed to rename panorama folder : {}", e.getMessage());
		}
	}
}
