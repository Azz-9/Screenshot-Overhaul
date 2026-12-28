package me.Azz_9.screenshot_overhaul.client.gui.components.recycleBin;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.ScrollableGallery;
import me.Azz_9.screenshot_overhaul.client.gui.components.recycleBin.content.RecycleBinEntryWidget;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBin;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinItem;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Dimension;
import me.azz_9.flex_lib.client.style.length.Length;

/** The deleted screenshots and panoramas, together. It only shows them: the screen does what the buttons ask. */
public class RecycleBinGalleryWidget extends ScrollableGallery<RecycleBinEntryWidget> {

	private static final int MIN_THUMBNAIL_WIDTH = 140;
	private static final int EMPTY_BUTTON_WIDTH = 120;

	private final @NotNull Consumer<RecycleBinItem> onRestoreRequested;
	private final @NotNull Consumer<RecycleBinItem> onDeleteRequested;
	private final @NotNull FlexButton emptyButton;

	private boolean loading = false;

	public RecycleBinGalleryWidget(
			final @NotNull Consumer<RecycleBinItem> onRestoreRequested,
			final @NotNull Consumer<RecycleBinItem> onDeleteRequested,
			final @NotNull Runnable onEmptyRequested
	) {
		super(Config.recycleBinSortOrder, Length.px(MIN_THUMBNAIL_WIDTH), 16f / 9f, "screenshot_overhaul.recycle_bin.no_item");
		this.onRestoreRequested = onRestoreRequested;
		this.onDeleteRequested = onDeleteRequested;

		// the favorites are those of the galleries
		getTopBar().remove(getFilterButton());
		getOpenFolderButton().setTooltip("screenshot_overhaul.recycle_bin.open_folder");

		emptyButton = new FlexButton();
		emptyButton.addText("screenshot_overhaul.recycle_bin.empty");
		Clicks.onPress(emptyButton, onEmptyRequested);
		emptyButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(EMPTY_BUTTON_WIDTH))
				.set(StyleProperties.MARGIN_LEFT, Dimension.auto());
		// only one auto margin, else the free space is split between the two buttons
		getOpenFolderButton().declaredStyle()
				.set(StyleProperties.MARGIN_LEFT, Length.zero());
		getTopBar().add(getTopBar().children().indexOf(getOpenFolderButton()), emptyButton);

		updateEmptyButton();
		reload();
	}

	/** Reads the recycle bin from the disk again. */
	public void reload() {
		if (loading) return;
		loading = true;

		CompletableFuture.supplyAsync(RecycleBin::load).whenCompleteAsync((items, error) -> {
			loading = false;
			if (error != null) {
				ScreenshotLogger.error("Could not load the recycle bin", error);
				return;
			}
			batchUpdate(() -> {
				setEntries(items.stream()
						.map(item -> new RecycleBinEntryWidget(getAspectRatio(), item, onRestoreRequested, onDeleteRequested))
						.toList());
				searchAndSort();
			});
			updateEmptyButton();
		}, MINECRAFT);
	}

	private void searchAndSort() {
		searchAndFilter(getSearchBar().value(), getFilterButton().value());
		sortEntries(getSortButton().value());
	}

	private void updateEmptyButton() {
		emptyButton.setDisabled(getEntries().isEmpty());
	}

	/** All the items, those hidden by the search included. */
	public @NotNull List<RecycleBinItem> getItems() {
		return getEntries().stream().map(RecycleBinEntryWidget::getItem).toList();
	}

	/**
	 * Removes the entry of {@code item} from the gallery. Does not touch the files.
	 *
	 * @return the removed entry, to give to {@link #putBack} if the action fails, or null if there was none
	 */
	public @Nullable RecycleBinEntryWidget takeOut(final @NotNull RecycleBinItem item) {
		RecycleBinEntryWidget entry = find(item);
		if (entry == null) return null;

		removeEntry(entry);
		updateEmptyButton();
		return entry;
	}

	public void putBack(final @NotNull RecycleBinEntryWidget entry) {
		// a reload may already have put it back
		if (find(entry.getItem()) != null) return;

		batchUpdate(() -> {
			addEntry(entry);
			searchAndSort();
		});
		updateEmptyButton();
	}

	public void clear() {
		setEntries(List.of());
		updateEmptyButton();
	}

	private @Nullable RecycleBinEntryWidget find(final @NotNull RecycleBinItem item) {
		for (RecycleBinEntryWidget entry : getEntries()) {
			if (entry.getItem().stored().directory().equals(item.stored().directory())) return entry;
		}
		return null;
	}

	@Override
	protected boolean isLoading() {
		return loading;
	}

	@Override
	protected @NotNull Path getFolderToOpen() {
		Path folder = Config.getAbsoluteRecycleBinDir();
		try {
			// it does not exist before the first deletion
			Files.createDirectories(folder);
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not create the recycle bin directory: {}", e.toString());
		}
		return folder;
	}
}
