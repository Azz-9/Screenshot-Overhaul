package me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.content;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractGalleryEntryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.EntryToggleButton;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;
import me.azz_9.flex_lib.client.FlexColors;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.flex_lib.client.event.input.InputEvent;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.FontStyle;

public class ScreenshotEntryWidget extends AbstractGalleryEntryWidget {

	// initial values
	private final String initialName;
	private final Metadata initialMetadata;

	// children
	private final ScreenshotThumbnailWidget thumbnailWidget;
	private final NameWidget nameWidget;

	private final Screenshot screenshot;

	public ScreenshotEntryWidget(
			final float aspectRatio,
			final Screenshot screenshot,
			final @Nullable Consumer<Screenshot> onThumbnailClicked,
			final Consumer<Screenshot> onDeleteRequested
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
			nameWidget.setTooltip(nameAlreadyTaken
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
				hidden -> ScreenshotLibrary.states().setHiddenFromMap(screenshot.pathRelativeToScreenshotDir(), hidden),
				ScreenshotLibrary.states().isHiddenFromMap(screenshot.pathRelativeToScreenshotDir())
		));

		this.thumbnailWidget.setTopRightButton(EntryToggleButton.createFavorite(
				BUTTON_SIZE,
				favorite -> ScreenshotLibrary.states().setFavorite(screenshot.pathRelativeToScreenshotDir(), favorite),
				ScreenshotLibrary.states().isFavorite(screenshot.pathRelativeToScreenshotDir())
		));

		add(thumbnailWidget);
		add(nameWidget);
	}

	public Screenshot getScreenshot() {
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
	public String getName() {
		return nameWidget.value();
	}

	@Override
	public String getPathRelativeToScreenshotDir() {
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
		// a copy: the editor changes the metadata of the screenshot in place
		screenshot.setMetadata(Metadata.copyOf(initialMetadata));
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
				ScreenshotLibrary.states().changeAbsoluteFilePath(oldPath, newPath);
			} catch (IOException e) {
				ScreenshotLogger.error("Failed to rename screenshot file : {}", e.getMessage());
			}
		}
	}
}
