package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

import me.Azz_9.flex_lib.client.config.TrackableChanges;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;
import me.Azz_9.flex_lib.client.gui.style.properties.FlexDirection;
import me.Azz_9.flex_lib.client.gui.style.properties.Position;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

public abstract class AbstractGalleryEntryWidget extends Div implements TrackableChanges {

	protected static final int BUTTON_SIZE = 8;
	protected static final int DEFAULT_NAME_HEIGHT = 30;

	private final @NonNull Path parentFolder;
	private boolean shownInGallery = true;

	protected AbstractGalleryEntryWidget(final @NotNull Path parentFolder) {
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.POSITION, Position.RELATIVE);

		this.parentFolder = parentFolder;
	}

	public void hideFromGallery() {
		shownInGallery = false;
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.NONE);
	}

	public void showInGallery() {
		shownInGallery = true;
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX);
	}

	public boolean isShownInGallery() {
		return shownInGallery;
	}

	protected abstract boolean hasNameChanged();

	public abstract void triggerLoad();

	public abstract @NonNull String getName();

	public abstract @NonNull String getPathRelativeToScreenshotDir();

	/**
	 * @return the folder containing this entry, relative to the screenshot directory, or null if it is directly inside it
	 */
	public @Nullable String getFolder() {
		Path parent = Path.of(getPathRelativeToScreenshotDir()).getParent();
		return parent == null ? null : parent.toString().replace('\\', '/');
	}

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
