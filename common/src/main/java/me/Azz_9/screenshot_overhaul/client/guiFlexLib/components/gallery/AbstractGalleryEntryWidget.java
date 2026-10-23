package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;
import me.Azz_9.flex_lib.client.gui.style.properties.FlexDirection;
import me.Azz_9.flex_lib.client.gui.style.properties.Position;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.gui.trackableChanges.TrackableChanges;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

public abstract class AbstractGalleryEntryWidget extends Div implements TrackableChanges {

	protected static final int BUTTON_SIZE = 10;
	protected static final int DEFAULT_NAME_HEIGHT = 30;

	private final @NonNull Path parentFolder;

	public AbstractGalleryEntryWidget(
			final @NotNull Dimension minWidth,
			final @NotNull Dimension maxWidth,
			final @NotNull Path parentFolder
	) {
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.POSITION, Position.RELATIVE);

		this.parentFolder = parentFolder;
	}

	public void hideFromGallery() {
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.NONE);
	}

	public void showInGallery() {
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX);
	}

	protected abstract boolean hasNameChanged();

	public abstract void triggerLoad();

	public abstract @NonNull String getName();

	public abstract @NonNull String getPathRelativeToScreenshotDir();

	public abstract long getTimestampOrLastModified();

	public abstract @Nullable String getWorldName();

	public abstract @Nullable String getServerIp();

	protected @NonNull Path getParentFolder() {
		return parentFolder;
	}

	@Override
	public boolean isValid() {
		return PathUtils.isValidFileName(getName()) && (!PathUtils.exists(getParentFolder(), getName()) || !hasNameChanged());
	}
}
