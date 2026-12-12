package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery;

import net.minecraft.util.Util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexText;
import me.Azz_9.flex_lib.client.gui.components.button.FlexCycleButton;
import me.Azz_9.flex_lib.client.gui.components.button.FlexIconButton;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.style.*;
import me.Azz_9.flex_lib.client.gui.style.grid.*;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.config.SavableObject;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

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

	private final @NotNull List<T> entries = new ArrayList<>();

	/** Sort mode the separators are computed for. */
	private @NotNull SortMode currentSortMode;
	private int batchDepth = 0;
	private boolean rebuildPending = false;

	protected ScrollableGallery(
			final @NotNull SavableObject<SortMode> sortConfig,
			final @NotNull Length minThumbnailWidth,
			final float aspectRatio
	) {
		this.aspectRatio = aspectRatio;
		this.currentSortMode = sortConfig.getValue();

		declaredStyle()
				.set(StyleProperties.MIN_HEIGHT, Length.zero())
				.set(StyleProperties.PADDING, Sides.of(Length.px(PADDING), Length.zero(), Length.px(PADDING), Length.px(PADDING)))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_SEMI_TRANSPARENT)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

		topBar = new Div();
		topBar.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.GAP, Length.px(PADDING))
				.set(StyleProperties.MARGIN, Sides.of(Length.zero(), Length.px(PADDING), Length.px(PADDING), Length.zero()));

		searchBar = new TextInput();
		searchBar.setHint("screenshot_overhaul.gallery_widget.search_bar.placeholder");
		searchBar.events().addEventListener(EventType.INPUT, _ -> searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue()));
		searchBar.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(150))
				.set(StyleProperties.HEIGHT, Length.px(20))
				.set(StyleProperties.FLEX_SHRINK, 2f);

		filterButton = FlexCycleButton.ofEnum(
				"screenshot_overhaul.gallery_widget.filter",
				FilterMode.ALL,
				filterMode -> searchAndFilter(getSearchBar().getValue(), filterMode)
		);
		filterButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(100))
				.set(StyleProperties.HEIGHT, Length.px(20));

		sortButton = FlexCycleButton.ofEnum(
				"screenshot_overhaul.gallery_widget.sort_by",
				sortConfig.getValue(),
				sortMode -> {
					sortConfig.setValue(sortMode);
					sortEntries(sortMode);
				}
		);
		sortButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(120))
				.set(StyleProperties.HEIGHT, Length.px(20));

		openFolderButton = FlexIconButton.basic20x20(CommonSprites.FOLDER_SPRITE);
		openFolderButton.events().addEventListener(EventType.MOUSE_DOWN, _ ->
				Util.getPlatform().openPath(Config.getInstance().getAbsoluteScreenshotsDir()));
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

		this.addAll(topBar, scrollableContent);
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
		};
	}

	private @NotNull Div createSeparator(final @NotNull String label) {
		Div separator = new Div();
		separator.declaredStyle()
				.set(StyleProperties.GRID_COLUMN, GridPlacement.lines(1, -1))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.GAP, Length.px(5))
				.set(StyleProperties.COLOR, Colors.GRAY);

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
