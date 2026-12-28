package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.gui.screen.RecycleBinScreen;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexText;
import me.azz_9.flex_lib.client.component.button.FlexCycleButton;
import me.azz_9.flex_lib.client.component.button.FlexIconButton;
import me.azz_9.flex_lib.client.component.image.LoadingSpinner;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.event.input.InputEvent;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.grid.*;
import me.azz_9.flex_lib.client.style.length.Dimension;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.*;
import me.azz_9.flex_lib.config.ConfigEntry;

public abstract class ScrollableGallery<T extends AbstractGalleryEntryWidget> extends Div {

	private static final int PADDING = 10;
	private static final int GRID_GAP = 14;

	private final float aspectRatio;

	private final @NotNull Div topBar;
	private final @NotNull TextInput searchBar;
	private final @NotNull FlexCycleButton<FilterMode> filterButton;
	private final @NotNull FlexCycleButton<SortMode> sortButton;
	private final @NotNull FlexIconButton openFolderButton;

	private final @NotNull Div scrollableContent;
	/** Shown over the gallery when it has no entry. */
	private final @NotNull Div emptyMessage;

	private final @NotNull List<T> entries = new ArrayList<>();

	/** Sort mode the separators are computed for. */
	private @NotNull SortMode currentSortMode;
	private int batchDepth = 0;
	private boolean rebuildPending = false;

	protected ScrollableGallery(
			final @NotNull ConfigEntry<SortMode> sortConfig,
			final @NotNull Length minThumbnailWidth,
			final float aspectRatio,
			final @NotNull String emptyMessageKey
	) {
		this.aspectRatio = aspectRatio;
		this.currentSortMode = sortConfig.value();

		declaredStyle()
				.set(StyleProperties.MIN_HEIGHT, Length.zero())
				.set(StyleProperties.PADDING, Sides.of(Length.px(PADDING), Length.zero(), Length.px(PADDING), Length.px(PADDING)))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.POSITION, Position.RELATIVE)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

		topBar = new Div();
		topBar.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.GAP, Length.px(PADDING))
				.set(StyleProperties.MARGIN, Sides.of(Length.zero(), Length.px(PADDING), Length.px(PADDING), Length.zero()));

		searchBar = new TextInput();
		searchBar.setNarrationLabel("screenshot_overhaul.gallery_widget.search_bar");
		searchBar.setHint("screenshot_overhaul.gallery_widget.search_bar.placeholder");
		searchBar.events().addEventListener(InputEvent.class, _ -> searchAndFilter(getSearchBar().value(), getFilterButton().value()));
		searchBar.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(150))
				.set(StyleProperties.HEIGHT, Length.px(20))
				.set(StyleProperties.FLEX_SHRINK, 2f);

		filterButton = FlexCycleButton.ofEnum(
				"screenshot_overhaul.gallery_widget.filter",
				FilterMode.ALL,
				filterMode -> searchAndFilter(getSearchBar().value(), filterMode)
		);
		filterButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(100))
				.set(StyleProperties.HEIGHT, Length.px(20));

		sortButton = FlexCycleButton.ofEnum(
				"screenshot_overhaul.gallery_widget.sort_by",
				sortConfig.value(),
				sortMode -> {
					sortConfig.setValue(sortMode);
					sortEntries(sortMode);
				}
		);
		sortButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(120))
				.set(StyleProperties.HEIGHT, Length.px(20));

		openFolderButton = FlexIconButton.basic20x20(CommonSprites.FOLDER_SPRITE);
		openFolderButton.setTooltip("screenshot_overhaul.gallery_widget.open_screenshot_folder");
		Clicks.onPress(openFolderButton, () ->
				Util.getPlatform().openPath(getFolderToOpen()));
		openFolderButton.declaredStyle()
				.set(StyleProperties.MARGIN_LEFT, Dimension.auto());

		topBar.addAll(searchBar, filterButton, sortButton, openFolderButton);

		scrollableContent = new Div();
		scrollableContent.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.DISPLAY, Display.GRID)
				.set(StyleProperties.GRID_TEMPLATE_COLUMNS, TrackList.of(Track.autoFill(TrackSize.minmax(minThumbnailWidth, TrackBreadth.fr(1)))))
				// keep the rows at their content height instead of stretching them to fill the grid
				.set(StyleProperties.ALIGN_CONTENT, AlignContent.START)
				.set(StyleProperties.GAP, Length.px(GRID_GAP))
				.set(StyleProperties.OVERFLOW_Y, Overflow.AUTO)
				.set(StyleProperties.SCROLL_BEHAVIOR, ScrollBehavior.SMOOTH)
				.set(StyleProperties.SCROLLBAR_INSET, new ScrollbarInset(ScrollbarWidth.THIN, PADDING))
				.set(StyleProperties.SCROLLBAR_WIDTH, ScrollbarWidth.THIN);

		emptyMessage = new Div();
		styleOverlay(emptyMessage);
		emptyMessage.declaredStyle()
				.set(StyleProperties.MINECRAFT_COLOR, Colors.GRAY)
				.set(StyleProperties.FONT_STYLE, FontStyle.ITALIC)
				.set(StyleProperties.DISPLAY, Display.NONE);
		emptyMessage.addText(emptyMessageKey);

		this.addAll(topBar, scrollableContent, emptyMessage, createLoadingOverlay());
	}

	/** Whether the content of the gallery is still being read from the disk. */
	protected boolean isLoading() {
		return !ScreenshotList.isLoaded();
	}

	/** The folder shown by the "open folder" button. */
	protected @NotNull Path getFolderToOpen() {
		return Config.getAbsoluteScreenshotsDir();
	}

	/** A button for the top bar, that opens the recycle bin over the current screen. */
	protected static @NotNull FlexIconButton createRecycleBinButton() {
		FlexIconButton button = FlexIconButton.basic20x20(CommonSprites.DELETE_SPRITE);
		button.setTooltip("screenshot_overhaul.recycle_bin");
		Clicks.onPress(button, () -> MINECRAFT.gui.setScreen(new RecycleBinScreen(MINECRAFT.gui.screen())));
		return button;
	}

	/** A spinner over the gallery while the screenshots are being read from the disk. */
	private @NotNull Div createLoadingOverlay() {
		Div overlay = new Div() {
			@Override
			public void render(final @NotNull GuiGraphicsExtractor graphics, final float opacity) {
				super.render(graphics, opacity);
				if (isLoading()) {
					LoadingSpinner.SPINNING_SQUARES.render(graphics, contentBox(), opacity);
				}
			}
		};
		styleOverlay(overlay);
		return overlay;
	}

	/** Makes {@code overlay} cover the gallery, center its content and let the pointer through. */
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

	public float getAspectRatio() {
		return aspectRatio;
	}

	public @NotNull Div getTopBar() {
		return topBar;
	}

	public @NotNull TextInput getSearchBar() {
		return searchBar;
	}

	public @NotNull FlexCycleButton<FilterMode> getFilterButton() {
		return filterButton;
	}

	public @NotNull FlexCycleButton<SortMode> getSortButton() {
		return sortButton;
	}

	public @NotNull FlexIconButton getOpenFolderButton() {
		return openFolderButton;
	}

	protected void setEntries(final @NotNull List<T> newEntries) {
		entries.clear();
		entries.addAll(newEntries);
		requestRebuild();
	}

	/** Removes {@code entry} from the gallery and rebuilds the grid. No-op when it is not an entry of this gallery. */
	protected void removeEntry(final @NotNull T entry) {
		if (entries.remove(entry)) {
			requestRebuild();
		}
	}

	/**
	 * Adds {@code entry} at the end of the gallery and rebuilds the grid. The caller sorts and filters afterwards,
	 * see {@link #batchUpdate}.
	 */
	protected void addEntry(final @NotNull T entry) {
		entries.add(entry);
		requestRebuild();
	}

	public @NotNull @UnmodifiableView List<T> getEntries() {
		return Collections.unmodifiableList(entries);
	}

	protected void searchAndFilter(final @NotNull String query, final @NotNull FilterMode mode) {
		for (T entry : entries) {
			if (isEntryVisible(entry, mode, query)) {
				entry.showInGallery();
			} else {
				entry.hideFromGallery();
			}
		}
		// the separators depend on which entries are visible
		requestRebuild();
	}

	protected void sortEntries(@NotNull SortMode mode) {
		entries.sort(switch (mode) {
			case DATE_ASC -> Comparator.comparingLong(e -> e.getTimestampOrLastModified());
			case DATE_DESC -> Comparator.comparingLong(e -> -e.getTimestampOrLastModified());
			case WORLD_NAME_ASC ->
					Comparator.comparing(AbstractGalleryEntryWidget::getWorldName, Comparator.nullsLast(Comparator.naturalOrder()));
			case WORLD_NAME_DESC ->
					Comparator.comparing(AbstractGalleryEntryWidget::getWorldName, Comparator.nullsLast(Comparator.reverseOrder()));
			case SERVER_IP_ASC ->
					Comparator.comparing(AbstractGalleryEntryWidget::getServerIp, Comparator.nullsLast(Comparator.naturalOrder()));
			case SERVER_IP_DESC ->
					Comparator.comparing(AbstractGalleryEntryWidget::getServerIp, Comparator.nullsLast(Comparator.reverseOrder()));
			// newest first inside each folder
			case FOLDER_ASC -> Comparator.comparing((T e) -> e.getFolder(), Comparator.nullsLast(Comparator.<String>naturalOrder()))
					.thenComparingLong(e -> -e.getTimestampOrLastModified());
			case FOLDER_DESC -> Comparator.comparing((T e) -> e.getFolder(), Comparator.nullsLast(Comparator.<String>reverseOrder()))
					.thenComparingLong(e -> -e.getTimestampOrLastModified());
		});

		currentSortMode = mode;
		requestRebuild();
	}

	/**
	 * Runs {@code updates} and rebuilds the grid once at the end instead of after each of
	 * {@link #setEntries}, {@link #searchAndFilter} and {@link #sortEntries} it calls.
	 */
	protected void batchUpdate(final @NotNull Runnable updates) {
		batchDepth++;
		try {
			updates.run();
		} finally {
			batchDepth--;
			if (batchDepth == 0 && rebuildPending) {
				rebuildPending = false;
				rebuildContent();
			}
		}
	}

	private void requestRebuild() {
		if (batchDepth > 0) {
			rebuildPending = true;
		} else {
			rebuildContent();
		}
	}

	/**
	 * Fills the grid with the entries in their current order. A separator spanning the whole width is added
	 * before the first visible entry of each group (day, world or server depending on the sort mode).
	 */
	private void rebuildContent() {
		emptyMessage.declaredStyle()
				.set(StyleProperties.DISPLAY, entries.isEmpty() ? Display.FLEX : Display.NONE);

		scrollableContent.removeAll();

		String lastLabel = null;
		for (T entry : entries) {
			if (entry.isShownInGallery()) {
				String label = getSeparatorLabel(entry, currentSortMode);
				if (!label.equals(lastLabel)) {
					scrollableContent.add(createSeparator(label));
					lastLabel = label;
				}
			}
			// hidden entries stay in the grid (display: none) so they can be shown again without a rebuild
			scrollableContent.add(entry);
		}
	}

	private @NotNull String getSeparatorLabel(final @NotNull T entry, final @NotNull SortMode mode) {
		return switch (mode) {
			case DATE_ASC, DATE_DESC -> Instant.ofEpochMilli(entry.getTimestampOrLastModified())
					.atZone(ZoneId.systemDefault())
					.toLocalDate()
					.format(DateTimeFormatter.ofPattern("dd LLLL yyyy"));
			case WORLD_NAME_ASC, WORLD_NAME_DESC -> entry.getWorldName() == null
					? "screenshot_overhaul.gallery_widget.separator.no_world"
					: entry.getWorldName();
			case SERVER_IP_ASC, SERVER_IP_DESC -> entry.getServerIp() == null
					? "screenshot_overhaul.gallery_widget.separator.no_server"
					: entry.getServerIp();
			case FOLDER_ASC, FOLDER_DESC -> entry.getFolder() == null
					? "screenshot_overhaul.gallery_widget.separator.no_folder"
					: entry.getFolder();
		};
	}

	private @NotNull Div createSeparator(final @NotNull String label) {
		Div separator = new Div();
		separator.declaredStyle()
				.set(StyleProperties.GRID_COLUMN, GridPlacement.lines(1, -1))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.GAP, Length.px(5))
				.set(StyleProperties.MINECRAFT_COLOR, Colors.GRAY);

		separator.addAll(createSeparatorLine(), FlexText.ofTranslatable(label), createSeparatorLine());
		return separator;
	}

	private @NotNull Div createSeparatorLine() {
		Div line = new Div();
		line.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.HEIGHT, Length.px(1))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.GRAY);
		return line;
	}

	protected boolean isEntryVisible(@NotNull T entry, @NotNull FilterMode mode, @NotNull String query) {
		String q = normalize(query);
		boolean visibleWithFilter = mode == FilterMode.ALL || mode == FilterMode.FAVORITES && ScreenshotManager.isFavorite(entry.getPathRelativeToScreenshotDir());
		boolean queryContainsName = q.isEmpty() || normalize(entry.getName()).contains(q);
		return visibleWithFilter && queryContainsName;
	}

	private String normalize(String value) {
		return Normalizer.normalize(value.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
	}
}
