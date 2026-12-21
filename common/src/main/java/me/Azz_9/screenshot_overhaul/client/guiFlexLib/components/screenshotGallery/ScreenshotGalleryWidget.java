package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.FlexLibCommon;
import me.Azz_9.flex_lib.client.cache.LRUFlexTextureCache;
import me.Azz_9.flex_lib.client.gui.components.button.FlexIconButton;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseDownEvent;
import me.Azz_9.flex_lib.client.gui.screens.FlexScreen;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.ScrollableGallery;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content.ScreenshotEntryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content.ScreenshotThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;

public class ScreenshotGalleryWidget extends ScrollableGallery<ScreenshotEntryWidget> {

	private static final int THUMBNAIL_PRELOAD_RADIUS = 2;

	// gallery content
	private final @Nullable Consumer<List<ScreenshotEntryWidget>> onEntriesChanged;
	private final @Nullable Consumer<Screenshot> onThumbnailClicked;
	private final @NotNull Consumer<Screenshot> onDeleteRequested;

	private final @NotNull AtomicBoolean refreshing = new AtomicBoolean(false);

	public <T extends FlexScreen> ScreenshotGalleryWidget(
			@Nullable Consumer<List<ScreenshotEntryWidget>> onEntriesChanged,
			@Nullable Consumer<Screenshot> onThumbnailClicked,
			@NotNull Consumer<Screenshot> onDeleteRequested,
			@NotNull Class<T> screenClass
	) {
		super(ConfigFlexLib.screenshotSortOrder, Length.px(140), 16f / 9f, "screenshot_overhaul.gallery_widget.no_screenshot");
		this.onEntriesChanged = onEntriesChanged;
		this.onThumbnailClicked = onThumbnailClicked;
		this.onDeleteRequested = onDeleteRequested;

		FlexIconButton settingsButton = FlexIconButton.basic20x20(CommonSprites.SETTINGS_SPRITE);
		settingsButton.tooltip("screenshot_overhaul.settings");
		settingsButton.events().addEventListener(MouseDownEvent.class, _ ->
				MINECRAFT.gui.setScreen(ConfigFlexLib.screen(MINECRAFT.gui.screen())));
		getTopBar().add(settingsButton);

		ScreenshotList.whenScreenshotsLoaded((screenshots -> {
			// make sure the player didn't leave the screen before building entries
			if (FlexLibCommon.isInFlexScreenClass(screenClass)) {
				rebuild(screenshots);
			}
		}));
	}

	// refresh

	/**
	 * Reads the screenshots from the disk again. The entries with pending edits are kept as they are.
	 *
	 * @param clearCache        whether the images are loaded again too
	 * @param onRefreshComplete called once the gallery shows the new content
	 */
	public void refresh(final boolean clearCache, final @Nullable Runnable onRefreshComplete) {
		if (!refreshing.compareAndSet(false, true)) return;

		ScreenshotLogger.info("Refreshing screenshot gallery entries");

		ScreenshotList.reloadAsync();
		ScreenshotList.whenScreenshotsLoaded(screenshots -> {
			if (clearCache) {
				LRUFlexTextureCache.clearCache(ScreenshotThumbnailWidget.MAX_THUMBNAIL_IMAGE_WIDTH);
				LRUFlexTextureCache.clearCache(FullViewWidget.MAX_TEXTURE_SIDE_SIZE);
			}
			rebuild(screenshots);
			refreshing.set(false);
			if (onRefreshComplete != null) onRefreshComplete.run();
		});
	}

	private void rebuild(final @NotNull List<Screenshot> screenshots) {
		batchUpdate(() -> {
			buildEntries(screenshots);
			searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue());
			sortEntries(getSortButton().getValue());
		});
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
	}

	/** The screenshot held by the entry of the same file as {@code screenshot}, or null if there is none. */
	public @Nullable Screenshot find(final @NotNull Screenshot screenshot) {
		int index = indexOf(screenshot);
		return index < 0 ? null : getEntries().get(index).getScreenshot();
	}

	/** The screenshot before {@code screenshot} among those shown in the gallery (not hidden by the search or the filter). */
	public @NotNull Optional<Screenshot> getPreviousVisibleScreenshot(final @NotNull Screenshot screenshot) {
		List<ScreenshotEntryWidget> entries = getEntries();
		for (int i = indexOf(screenshot) - 1; i >= 0; i--) {
			if (entries.get(i).isShownInGallery())
				return Optional.of(entries.get(i).getScreenshot());
		}
		return Optional.empty();
	}

	/** The screenshot after {@code screenshot} among those shown in the gallery (not hidden by the search or the filter). */
	public @NotNull Optional<Screenshot> getNextVisibleScreenshot(final @NotNull Screenshot screenshot) {
		List<ScreenshotEntryWidget> entries = getEntries();
		int index = indexOf(screenshot);
		if (index >= 0) {
			for (int i = indexOf(screenshot) + 1; i < entries.size(); i++) {
				if (entries.get(i).isShownInGallery())
					return Optional.of(entries.get(i).getScreenshot());
			}
		}
		return Optional.empty();
	}

	/** Index of the entry of {@code screenshot}, or -1. */
	public int indexOf(final @NotNull Screenshot screenshot) {
		List<ScreenshotEntryWidget> entries = getEntries();
		for (int i = 0; i < entries.size(); i++) {
			if (entries.get(i).getScreenshot().equals(screenshot)) return i;
		}
		return -1;
	}

	/**
	 * Removes the entry of {@code screenshot} from the gallery. Does not touch the file.
	 *
	 * @return the removed entry, to give to {@link #restoreEntry} if the deletion fails, or null if there was none
	 */
	public @Nullable ScreenshotEntryWidget removeEntry(final @NotNull Screenshot screenshot) {
		int index = indexOf(screenshot);
		if (index < 0) return null;

		ScreenshotEntryWidget entry = getEntries().get(index);
		removeEntry(entry);
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
		return entry;
	}

	/** Puts back an entry taken out by {@link #removeEntry}, keeping its pending edits, at its place in the order. */
	public void restoreEntry(final @NotNull ScreenshotEntryWidget entry) {
		// a refresh may already have put the screenshot back
		if (indexOf(entry.getScreenshot()) >= 0) return;

		batchUpdate(() -> {
			addEntry(entry);
			searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue());
			sortEntries(getSortButton().getValue());
		});
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
	}

	/** Loads the thumbnails of the entries around {@code screenshot}, so they are ready when the full view closes. */
	public void preloadAround(final @NotNull Screenshot screenshot) {
		List<ScreenshotEntryWidget> entries = getEntries();
		int index = indexOf(screenshot);
		if (index < 0) return;
		for (int i = Math.max(0, index - THUMBNAIL_PRELOAD_RADIUS); i <= Math.min(entries.size() - 1, index + THUMBNAIL_PRELOAD_RADIUS); i++) {
			entries.get(i).triggerLoad();
		}
	}

	private void buildEntries(@NotNull List<Screenshot> screenshots) {
		Map<Screenshot, ScreenshotEntryWidget> previousEntries = new HashMap<>();
		for (ScreenshotEntryWidget entry : getEntries()) {
			previousEntries.put(entry.getScreenshot(), entry);
		}

		List<ScreenshotEntryWidget> newEntries = new ArrayList<>();
		for (Screenshot screenshot : screenshots) {
			// reusing an entry keeps its pending edits, and its thumbnail does not fade in again
			ScreenshotEntryWidget previous = previousEntries.get(screenshot);
			if (previous != null && (previous.hasChanged()
					|| previous.getScreenshot().getMetadata().equals(screenshot.getMetadata()))) {
				newEntries.add(previous);
				continue;
			}
			newEntries.add(new ScreenshotEntryWidget(
					getAspectRatio(),
					screenshot,
					onThumbnailClicked,
					onDeleteRequested
			));
		}
		setEntries(newEntries);
	}
}
