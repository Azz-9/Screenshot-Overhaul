package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery;

import net.minecraft.util.Util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;

import me.Azz_9.flex_lib.client.gui.FlexColors;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.FlexCycleButton;
import me.Azz_9.flex_lib.client.gui.components.FlexIconButton;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.grid.Track;
import me.Azz_9.flex_lib.client.gui.style.grid.TrackBreadth;
import me.Azz_9.flex_lib.client.gui.style.grid.TrackList;
import me.Azz_9.flex_lib.client.gui.style.grid.TrackSize;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;
import me.Azz_9.flex_lib.client.gui.style.properties.FlexDirection;
import me.Azz_9.flex_lib.client.gui.style.properties.Overflow;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.config.SavableObject;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

public abstract class ScrollableGallery<T extends AbstractGalleryEntryWidget> extends Div {

	private final @NotNull Length minThumbnailWidth;
	private final @NotNull Length maxThumbnailWidth;
	private final float aspectRatio;

	private final @NotNull FlexCycleButton<FilterMode> filterButton;
	private final @NotNull FlexCycleButton<SortMode> sortButton;

	private final @NotNull Div scrollableContent;

	private final @NotNull List<T> entries = new ArrayList<>();

	protected ScrollableGallery(
			final @NotNull SavableObject<SortMode> sortConfig,
			final @NotNull Length minThumbnailWidth,
			final @NotNull Length maxThumbnailWidth,
			final float aspectRatio
	) {
		this.minThumbnailWidth = minThumbnailWidth;
		this.maxThumbnailWidth = maxThumbnailWidth;
		this.aspectRatio = aspectRatio;

		declaredStyle()
				.set(StyleProperties.PADDING, Sides.of(Length.px(10)))
				.set(StyleProperties.BACKGROUND_COLOR, FlexColors.alpha(0x7f, FlexColors.BLACK))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

		Div topbar = new Div();
		topbar.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.GAP, Length.px(10))
				.set(StyleProperties.MARGIN_BOTTOM, Length.px(10));

		FlexButton searchBar = new FlexButton();
		searchBar.addText("screenshot_overhaul.gallery_widget.search_bar.placeholder");
		searchBar.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(150))
				.set(StyleProperties.HEIGHT, Length.px(20));

		filterButton = FlexCycleButton.ofEnum(
				"screenshot_overhaul.gallery_widget.filter",
				FilterMode.ALL,
				filterMode -> System.out.println(filterMode) // TODO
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

		FlexIconButton openFolderBtn = FlexIconButton.basic20x20(CommonSprites.FOLDER_SPRITE);
		openFolderBtn.events().addEventListener(EventType.MOUSE_DOWN, _ ->
				Util.getPlatform().openPath(Config.getInstance().getAbsoluteScreenshotsDir()));
		openFolderBtn.declaredStyle()
				.set(StyleProperties.MARGIN_LEFT, Dimension.auto());

		topbar.addAll(searchBar, filterButton, sortButton, openFolderBtn);

		scrollableContent = new Div();
		scrollableContent.declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.DISPLAY, Display.GRID)
				.set(StyleProperties.GRID_TEMPLATE_COLUMNS, TrackList.of(Track.autoFill(TrackSize.minmax(getMinThumbnailWidth(), TrackBreadth.fr(1)))))
				.set(StyleProperties.GAP, Length.px(14))
				.set(StyleProperties.OVERFLOW_Y, Overflow.AUTO)
				.set(StyleProperties.BACKGROUND_COLOR, FlexColors.REBECCAPURPLE);

		this.addAll(topbar, scrollableContent);
	}

	public @NotNull Length getMinThumbnailWidth() {
		return minThumbnailWidth;
	}

	public @NotNull Length getMaxThumbnailWidth() {
		return maxThumbnailWidth;
	}

	public float getAspectRatio() {
		return aspectRatio;
	}

	public @NotNull FlexCycleButton<FilterMode> getFilterButton() {
		return filterButton;
	}

	public @NotNull FlexCycleButton<SortMode> getSortButton() {
		return sortButton;
	}

	protected void setEntries(final @NotNull List<T> newEntries) {
		scrollableContent.removeAll();
		entries.clear();
		for (T entry : newEntries) {
			entries.add(entry);
			scrollableContent.add(entry);
		}
	}

	public @NotNull @UnmodifiableView List<T> getEntries() {
		return Collections.unmodifiableList(entries);
	}

	protected void searchAndFilter(final @NotNull String query, final @NotNull FilterMode mode) {
		String q = query.strip().toLowerCase(Locale.ROOT);

		for (T entry : entries) {
			if (isEntryVisible(entry, mode, q)) {
				entry.showInGallery();
			} else {
				entry.hideFromGallery();
			}
		}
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
	}

	protected boolean isEntryVisible(@NotNull T entry, @NotNull FilterMode mode, @NotNull String query) {
		return (mode == FilterMode.ALL || mode == FilterMode.FAVORITES && ScreenshotManager.isFavorite(entry.getPathRelativeToScreenshotDir()))
				&& (query.isEmpty() || entry.getName().toLowerCase(Locale.ROOT).contains(query));
	}
}
