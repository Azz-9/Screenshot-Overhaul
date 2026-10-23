package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.AbstractGalleryEntryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.EntryToggleButton;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

public class ScreenshotEntryWidget extends AbstractGalleryEntryWidget {

	private final @NotNull String INITIAL_NAME;
	private final @NotNull Metadata INITIAL_METADATA;

	private final @NotNull Screenshot screenshot;

	private final @NotNull ScreenshotThumbnailWidget thumbnailWidget;
	private final @NotNull NameWidget nameWidget;

	public ScreenshotEntryWidget(
			final @NotNull Dimension minWidth,
			final @NotNull Dimension maxWidth,
			final float aspectRatio,
			final @NotNull Screenshot screenshot,
			final @Nullable Consumer<Screenshot> onThumbnailClicked,
			final @NotNull Consumer<Screenshot> onDeleteRequested
	) {
		super(minWidth, maxWidth, screenshot.file().getParentFile().toPath());
		this.INITIAL_NAME = screenshot.file().getName();
		this.INITIAL_METADATA = Metadata.copyOf(screenshot.getMetadata());

		this.screenshot = screenshot;

		this.thumbnailWidget = new ScreenshotThumbnailWidget(aspectRatio, screenshot, onThumbnailClicked, onDeleteRequested);
		this.nameWidget = new NameWidget(Length.px(DEFAULT_NAME_HEIGHT));

		int dot = INITIAL_NAME.lastIndexOf('.');
		String extension = dot == -1 ? "" : INITIAL_NAME.substring(dot);
		// TODO set predicate, set on change listener sur nameWidget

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

	@Override
	protected boolean hasNameChanged() {
		return !INITIAL_NAME.equals(getName());
	}

	@Override
	public void triggerLoad() {
		thumbnailWidget.load();
	}

	@Override
	public @NotNull String getName() {
		//TODO return nameWidget.getText();
		return INITIAL_NAME;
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
		return !INITIAL_METADATA.equals(screenshot.getMetadata());
	}

	@Override
	public void revertChanges() {
		//TODO nameWidget.setText(INITIAL_NAME);
		screenshot.setMetadata(INITIAL_METADATA);
	}

	@Override
	public void commitChanges() {
		if (hasMetadataChanged()) {
			try {
				MetadataUtils.update(screenshot.file(), screenshot.getMetadata());
			} catch (Exception e) {
				ScreenshotLogger.error("Could not save metadata for {}", screenshot.file().getName());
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
