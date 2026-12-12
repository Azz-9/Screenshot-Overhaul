package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.FlexLibCommon;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.img.LoadingSpinner;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.screens.FlexScreen;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.cache.PanoramaTextureCache;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.ScrollableGallery;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery.content.PanoramaEntryWidget;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;

public class PanoramaGalleryWidget extends ScrollableGallery<PanoramaEntryWidget> {

	private static final int MIN_THUMBNAIL_WIDTH = 170;
	private static final int RESET_BUTTON_WIDTH = 120;

	private final @Nullable Consumer<List<PanoramaEntryWidget>> onEntriesChanged;
	private final @Nullable Consumer<Panorama> onThumbnailClicked;
	private final @NotNull Consumer<Panorama> onDeleteRequested;

	/** Shown over the gallery when it has no entry. */
	private final @NotNull Div emptyMessage;

	private final @NotNull AtomicBoolean refreshing = new AtomicBoolean(false);

	public <T extends FlexScreen> PanoramaGalleryWidget(
			final @Nullable Consumer<List<PanoramaEntryWidget>> onEntriesChanged,
			final @Nullable Consumer<Panorama> onThumbnailClicked,
			final @NotNull Consumer<Panorama> onDeleteRequested,
			final @Nullable Runnable onResetToDefault,
			final @NotNull Class<T> screenClass
	) {
		super(Config.getInstance().panoramaSortOrder, Length.px(MIN_THUMBNAIL_WIDTH), 1f);
		this.onEntriesChanged = onEntriesChanged;
		this.onThumbnailClicked = onThumbnailClicked;
		this.onDeleteRequested = onDeleteRequested;

		if (onResetToDefault != null) {
			addResetButton(onResetToDefault);
		}

		declaredStyle()
				.set(StyleProperties.POSITION, Position.RELATIVE);

		emptyMessage = createOverlay();
		emptyMessage.declaredStyle()
				.set(StyleProperties.COLOR, Colors.GRAY)
				.set(StyleProperties.FONT_STYLE, FontStyle.ITALIC)
				.set(StyleProperties.DISPLAY, Display.NONE);
		emptyMessage.addText("screenshot_overhaul.gallery_widget.no_panorama");

		add(emptyMessage);
		add(createLoadingOverlay());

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
		resetButton.events().addEventListener(EventType.MOUSE_DOWN, _ -> onResetToDefault.run());
		resetButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(RESET_BUTTON_WIDTH))
				.set(StyleProperties.MARGIN_LEFT, Dimension.auto());

		// only one auto margin, else the free space is split between the two buttons
		getOpenFolderButton().declaredStyle()
				.set(StyleProperties.MARGIN_LEFT, Length.zero());

		getTopBar().add(getTopBar().children().indexOf(getOpenFolderButton()), resetButton);
	}

	/** A box covering the gallery, centering its content and letting the pointer through. */
	private static @NotNull Div createOverlay() {
		Div overlay = new Div();
		styleOverlay(overlay);
		return overlay;
	}

	private static @NotNull Div createLoadingOverlay() {
		Div overlay = new Div() {
			@Override
			public void render(final @NotNull GuiGraphicsExtractor graphics, final float opacity) {
				super.render(graphics, opacity);
				if (!ScreenshotList.isLoaded()) {
					LoadingSpinner.SPINNING_SQUARES.render(graphics, contentBox(), opacity);
				}
			}
		};
		styleOverlay(overlay);
		return overlay;
	}

	private static void styleOverlay(final @NotNull Div overlay) {
		overlay.declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.LEFT, Length.zero())
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.POINTER_EVENTS, false);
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

	public void refresh(final boolean clearCache) {
		if (!refreshing.compareAndSet(false, true)) return;

		ScreenshotLogger.info("Refreshing panorama gallery entries");

		ScreenshotList.reloadAsync();
		ScreenshotList.whenPanoramasLoaded(panoramas -> {
			if (clearCache) PanoramaTextureCache.clearCache();
			rebuild(panoramas);
			refreshing.set(false);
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
		List<PanoramaEntryWidget> newEntries = new ArrayList<>();
		for (Panorama panorama : panoramas) {
			// an incomplete panorama can neither be previewed nor used
			if (!panorama.isComplete()) continue;
			newEntries.add(new PanoramaEntryWidget(panorama, onThumbnailClicked, onDeleteRequested));
		}
		setEntries(newEntries);
	}

	private void onEntriesUpdated() {
		emptyMessage.declaredStyle()
				.set(StyleProperties.DISPLAY, getEntries().isEmpty() ? Display.FLEX : Display.NONE);
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
	}
}
