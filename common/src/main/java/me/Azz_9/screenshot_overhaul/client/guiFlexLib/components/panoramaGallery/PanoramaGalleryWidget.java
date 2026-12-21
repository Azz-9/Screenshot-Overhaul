package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.FlexLibCommon;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseDownEvent;
import me.Azz_9.flex_lib.client.gui.screens.FlexScreen;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.cache.PanoramaTextureCache;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.ScrollableGallery;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery.content.PanoramaEntryWidget;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;

public class PanoramaGalleryWidget extends ScrollableGallery<PanoramaEntryWidget> {

	private static final int MIN_THUMBNAIL_WIDTH = 170;
	private static final int RESET_BUTTON_WIDTH = 120;

	private final @Nullable Consumer<List<PanoramaEntryWidget>> onEntriesChanged;
	private final @Nullable Consumer<Panorama> onThumbnailClicked;
	private final @NotNull Consumer<Panorama> onDeleteRequested;

	private final @NotNull AtomicBoolean refreshing = new AtomicBoolean(false);

	public <T extends FlexScreen> PanoramaGalleryWidget(
			final @Nullable Consumer<List<PanoramaEntryWidget>> onEntriesChanged,
			final @Nullable Consumer<Panorama> onThumbnailClicked,
			final @NotNull Consumer<Panorama> onDeleteRequested,
			final @Nullable Runnable onResetToDefault,
			final @NotNull Class<T> screenClass
	) {
		super(ConfigFlexLib.panoramaSortOrder, Length.px(MIN_THUMBNAIL_WIDTH), 1f,
				"screenshot_overhaul.gallery_widget.no_panorama");
		this.onEntriesChanged = onEntriesChanged;
		this.onThumbnailClicked = onThumbnailClicked;
		this.onDeleteRequested = onDeleteRequested;

		if (onResetToDefault != null) {
			addResetButton(onResetToDefault);
		}

		ScreenshotList.whenPanoramasLoaded(panoramas -> {
			// make sure the player didn't leave the screen before building entries
			if (FlexLibCommon.isInFlexScreenClass(screenClass)) {
				rebuild(panoramas);
			}
		});
	}

	/** Puts the button right before the "open folder" one, both at the right end of the top bar. */
	private void addResetButton(final @NotNull Runnable onResetToDefault) {
		FlexButton resetButton = new FlexButton();
		resetButton.addText("screenshot_overhaul.panorama_gallery.reset");
		resetButton.events().addEventListener(MouseDownEvent.class, _ -> onResetToDefault.run());
		resetButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(RESET_BUTTON_WIDTH))
				.set(StyleProperties.MARGIN_LEFT, Dimension.auto());

		// only one auto margin, else the free space is split between the two buttons
		getOpenFolderButton().declaredStyle()
				.set(StyleProperties.MARGIN_LEFT, Length.zero());

		getTopBar().add(getTopBar().children().indexOf(getOpenFolderButton()), resetButton);
	}

	/** Index of the entry of {@code panorama}, or -1. */
	public int indexOf(final @NotNull Panorama panorama) {
		List<PanoramaEntryWidget> entries = getEntries();
		for (int i = 0; i < entries.size(); i++) {
			if (entries.get(i).getPanorama().folder().equals(panorama.folder())) return i;
		}
		return -1;
	}

	/**
	 * Removes the entry of {@code panorama} from the gallery. Does not touch the files.
	 *
	 * @return the removed entry, to give to {@link #restoreEntry} if the deletion fails, or null if there was none
	 */
	public @Nullable PanoramaEntryWidget removeEntry(final @NotNull Panorama panorama) {
		int index = indexOf(panorama);
		if (index < 0) return null;

		PanoramaEntryWidget entry = getEntries().get(index);
		removeEntry(entry);
		onEntriesUpdated();
		return entry;
	}

	/** Puts back an entry taken out by {@link #removeEntry}, keeping its pending edits, at its place in the order. */
	public void restoreEntry(final @NotNull PanoramaEntryWidget entry) {
		// a refresh may already have put the panorama back
		if (indexOf(entry.getPanorama()) >= 0) return;

		batchUpdate(() -> {
			addEntry(entry);
			searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue());
			sortEntries(getSortButton().getValue());
		});
		onEntriesUpdated();
	}

	// refresh

	/**
	 * Reads the panoramas from the disk again. The entries with pending edits are kept as they are.
	 *
	 * @param clearCache        whether the preview textures are loaded again too
	 * @param onRefreshComplete called once the gallery shows the new content
	 */
	public void refresh(final boolean clearCache, final @Nullable Runnable onRefreshComplete) {
		if (!refreshing.compareAndSet(false, true)) return;

		ScreenshotLogger.info("Refreshing panorama gallery entries");

		ScreenshotList.reloadAsync();
		ScreenshotList.whenPanoramasLoaded(panoramas -> {
			if (clearCache) PanoramaTextureCache.clearCache();
			rebuild(panoramas);
			refreshing.set(false);
			if (onRefreshComplete != null) onRefreshComplete.run();
		});
	}

	private void rebuild(final @NotNull List<Panorama> panoramas) {
		batchUpdate(() -> {
			buildEntries(panoramas);
			searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue());
			sortEntries(getSortButton().getValue());
		});
		onEntriesUpdated();
	}

	private void buildEntries(final @NotNull List<Panorama> panoramas) {
		// panoramas are equal when they have the same id, folder and face files
		Map<Panorama, PanoramaEntryWidget> previousEntries = new HashMap<>();
		for (PanoramaEntryWidget entry : getEntries()) {
			previousEntries.put(entry.getPanorama(), entry);
		}

		List<PanoramaEntryWidget> newEntries = new ArrayList<>();
		for (Panorama panorama : panoramas) {
			// an incomplete panorama can neither be previewed nor used
			if (!panorama.isComplete()) continue;

			// reusing an entry keeps its pending rename and the angle of its preview
			PanoramaEntryWidget previous = previousEntries.get(panorama);
			if (previous != null && (previous.hasChanged() || haveSameMetadata(previous.getPanorama(), panorama))) {
				newEntries.add(previous);
				continue;
			}
			newEntries.add(new PanoramaEntryWidget(panorama, onThumbnailClicked, onDeleteRequested));
		}
		setEntries(newEntries);
	}

	private static boolean haveSameMetadata(final @NotNull Panorama first, final @NotNull Panorama second) {
		return first.presentFaces().stream().map(Screenshot::getMetadata).toList()
				.equals(second.presentFaces().stream().map(Screenshot::getMetadata).toList());
	}

	private void onEntriesUpdated() {
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
	}
}
