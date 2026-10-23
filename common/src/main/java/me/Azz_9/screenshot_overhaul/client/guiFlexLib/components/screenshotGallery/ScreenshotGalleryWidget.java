package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.FlexLibCommon;
import me.Azz_9.flex_lib.client.gui.screens.FlexScreen;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.ScrollableGallery;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content.ScreenshotEntryWidget;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;

public class ScreenshotGalleryWidget extends ScrollableGallery<ScreenshotEntryWidget> {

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
		super(Config.getInstance().screenshotSortOrder, Length.px(140), Length.px(260), 16f / 9f);
		this.onEntriesChanged = onEntriesChanged;
		this.onThumbnailClicked = onThumbnailClicked;
		this.onDeleteRequested = onDeleteRequested;

		ScreenshotList.whenScreenshotsLoaded((screenshots -> {
			// make sure the player didn't leave the screen before building entries
			if (FlexLibCommon.isInFlexScreenClass(screenClass)) {
				buildEntries(screenshots);
				//searchAndFilter(getSearchBar().getValue(), getFilterButton().getValue());
				sortEntries(getSortButton().getValue());
			}
		}));
	}

	private void buildEntries(@NotNull List<Screenshot> screenshots) {
		List<ScreenshotEntryWidget> newEntries = new ArrayList<>();
		for (Screenshot screenshot : screenshots) {
			newEntries.add(new ScreenshotEntryWidget(
					getMinThumbnailWidth(),
					getMaxThumbnailWidth(),
					getAspectRatio(),
					screenshot,
					onThumbnailClicked,
					onDeleteRequested
			));
		}
		setEntries(newEntries);
		if (onEntriesChanged != null) onEntriesChanged.accept(getEntries());
	}
}
