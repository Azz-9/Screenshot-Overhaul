package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content;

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
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

public class ScreenshotEntryWidget extends AbstractGalleryEntryWidget {

	// initial values
	private final @NotNull String initialName;
	private final @NotNull Metadata initialMetadata;

	// children
	private final @NotNull ScreenshotThumbnailWidget thumbnailWidget;
	private final @NotNull NameWidget nameWidget;

	private final @NotNull Screenshot screenshot;

	public ScreenshotEntryWidget(
			final float aspectRatio,
			final @NotNull Screenshot screenshot,
			final @Nullable Consumer<Screenshot> onThumbnailClicked,
			final @NotNull Consumer<Screenshot> onDeleteRequested
	) {
		super(screenshot.file().getParentFile().toPath());
		this.initialName = screenshot.file().getName();
		this.initialMetadata = Metadata.copyOf(screenshot.getMetadata());

		this.screenshot = screenshot;

		this.thumbnailWidget = new ScreenshotThumbnailWidget(aspectRatio, screenshot, onThumbnailClicked, onDeleteRequested);
		this.nameWidget = new NameWidget(Length.px(DEFAULT_NAME_HEIGHT), initialName);

		int dot = initialName.lastIndexOf('.');
		String extension = dot == -1 ? "" : initialName.substring(dot);
		nameWidget.setValidator(value -> value.endsWith(extension) && PathUtils.isValidString(value));
		nameWidget.events().addEventListener(InputEvent.class, _ -> {
			boolean hasNameChanged = hasNameChanged();
			boolean nameAlreadyTaken = PathUtils.exists(getParentFolder(), getName()) && hasNameChanged;
			boolean invalidName = !PathUtils.isValidFileName(getName()) || nameAlreadyTaken;

			nameWidget.declaredStyle().set(
					StyleProperties.FONT_STYLE,
					hasNameChanged
							? FontStyle.ITALIC
							: FontStyle.NORMAL
			);
			nameWidget.tooltip(nameAlreadyTaken
					? "screenshot_overhaul.gallery_widget.entry.name_already_taken"
					: null
			);
			nameWidget.declaredStyle().set(
					StyleProperties.MINECRAFT_COLOR,
					invalidName
							? FlexColors.MINECRAFT_RED
							: TextInput.TEXT_COLOR
			);
		});

		this.thumbnailWidget.setTopLeftButton(EntryToggleButton.createHideFromMap(
				BUTTON_SIZE,
				hidden -> ScreenshotManager.setHiddenFromMap(screenshot.pathRelativeToScreenshotDir(), hidden),
				ScreenshotManager.isHiddenFromMap(screenshot.pathRelativeToScreenshotDir())
		));

		this.thumbnailWidget.setTopRightButton(EntryToggleButton.createFavorite(
				BUTTON_SIZE,
				favorite -> ScreenshotManager.setFavorite(screenshot.pathRelativeToScreenshotDir(), favorite),
				ScreenshotManager.isFavorite(screenshot.pathRelativeToScreenshotDir())
		));

		add(thumbnailWidget);
		add(nameWidget);
	}

	public @NotNull Screenshot getScreenshot() {
		return screenshot;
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
		return screenshot.pathRelativeToScreenshotDir();
	}

	@Override
	public long getTimestampOrLastModified() {
		Long timestamp = screenshot.getMetadata().getTimestamp();
		if (timestamp != null) {
			return timestamp;
		}
		return screenshot.file().lastModified();
	}

	@Override
	public @Nullable String getWorldName() {
		return screenshot.getMetadata().getWorldName();
	}

	@Override
	public @Nullable String getServerIp() {
		return screenshot.getMetadata().getServerIp();
	}

	@Override
	public boolean hasChanged() {
		return hasNameChanged() || hasMetadataChanged();
	}

	public boolean hasMetadataChanged() {
		return !initialMetadata.equals(screenshot.getMetadata());
	}

	@Override
	public void revertChanges() {
		nameWidget.setValue(initialName);
		screenshot.setMetadata(initialMetadata);
	}

	@Override
	public void commitChanges() {
		if (hasMetadataChanged()) {
			try {
				MetadataUtils.update(screenshot.file(), screenshot.getMetadata());
			} catch (Exception e) {
				ScreenshotLogger.error("Could not save metadata for {} : {}", screenshot.file().getName(), e.getMessage());
			}
		}
		if (hasNameChanged()) {
			Path oldPath = screenshot.file().toPath();
			Path newPath = screenshot.file().toPath().resolveSibling(getName());
			try {
				Files.move(oldPath, newPath);
				ScreenshotManager.changeAbsoluteFilePath(oldPath, newPath);
			} catch (IOException e) {
				ScreenshotLogger.error("Failed to rename screenshot file : {}", e.getMessage());
			}
		}
	}
}
