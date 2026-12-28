package me.Azz_9.screenshot_overhaul.client.gui.screen;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.gui.components.dialog.ConfirmDialog;
import me.Azz_9.screenshot_overhaul.client.gui.components.recycleBin.RecycleBinGalleryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.recycleBin.content.RecycleBinEntryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.gui.components.toasts.CustomToastId;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBin;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinItem;
import me.Azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.config.gui.SavableScreen;
import me.azz_9.flex_lib.client.screen.FlexScreen;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.*;

/**
 * The deleted screenshots and panoramas, to restore them or delete them for good. Everything is done at once: there is
 * nothing to save, unlike in the galleries.
 */
public class RecycleBinScreen extends FlexScreen {

	private static final int MARGIN = 10;
	private static final int DONE_BUTTON_WIDTH = 200;

	private @Nullable RecycleBinGalleryWidget gallery;
	private @Nullable Div bottomBar;
	private @Nullable ConfirmDialog dialog;

	public RecycleBinScreen(final @Nullable Screen parent) {
		super(Component.translatable("screenshot_overhaul.recycle_bin"), parent);
	}

	@Override
	protected void onInit() {
		dialog = null;

		root().declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

		gallery = new RecycleBinGalleryWidget(this::restore, this::deletePermanently, this::askToEmpty);
		gallery.declaredStyle()
				.set(StyleProperties.MARGIN, Sides.of(Length.px(MARGIN), Length.px(MARGIN), Length.zero(), Length.px(MARGIN)))
				.set(StyleProperties.FLEX_GROW, 1f);

		FlexButton doneButton = new FlexButton();
		doneButton.addText("gui.done");
		Clicks.onPress(doneButton, this::onClose);
		doneButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(DONE_BUTTON_WIDTH));

		// the bar of the other galleries
		bottomBar = new Div();
		bottomBar.declaredStyle()
				.set(StyleProperties.HEIGHT, Length.px(SavableScreen.BOTTOM_BAR_HEIGHT))
				.set(StyleProperties.FLEX_SHRINK, 0f)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.BORDER_TOP, Border.of(Length.px(1), LineStyle.SOLID, SavableScreen.BOTTOM_BAR_BORDER_COLOR));
		bottomBar.add(doneButton);

		root().addAll(gallery, bottomBar);
	}

	// actions

	private void restore(final @NonNull RecycleBinItem item) {
		run(item, RecycleBin::restore, () -> SystemToast.add(
				MINECRAFT.gui.toastManager(),
				CustomToastId.SCREENSHOT_RESTORE_FAILED,
				Component.translatable("screenshot_overhaul.restore_failed.title"),
				Component.translatable("screenshot_overhaul.restore_failed.message", item.name())
		));
	}

	private void deletePermanently(final @NonNull RecycleBinItem item) {
		run(item, RecycleBin::deletePermanently, () -> DeleteScreenshot.showFailureToast(item.name()));
	}

	/** Takes {@code item} out of the gallery at once, then runs {@code action}; the entry comes back if it fails. */
	private void run(final @NonNull RecycleBinItem item, final @NonNull Predicate<RecycleBinItem> action, final @NonNull Runnable onFailure) {
		if (gallery == null) return;
		RecycleBinGalleryWidget shownGallery = gallery;

		RecycleBinEntryWidget entry = shownGallery.takeOut(item);
		// the focused button is gone with its entry
		requestFocus(null);
		if (entry == null) return;

		CompletableFuture.runAsync(() -> {
			if (action.test(item)) return;
			MINECRAFT.execute(() -> {
				shownGallery.putBack(entry);
				onFailure.run();
			});
		});
	}

	private void askToEmpty() {
		if (gallery == null || dialog != null) return;

		// what is confirmed is what gets deleted, even if something is added to the bin in the meantime
		List<RecycleBinItem> items = gallery.getItems();
		if (items.isEmpty()) return;

		dialog = new ConfirmDialog(
				Component.translatable("screenshot_overhaul.recycle_bin.empty_dialog.title"),
				Component.translatable("screenshot_overhaul.recycle_bin.empty_dialog.body", items.size()),
				"screenshot_overhaul.recycle_bin.empty_dialog.confirm",
				() -> {
					hideDialog();
					empty(items);
				},
				this::hideDialog
		);
		setCoveredDisabled(true);
		root().add(dialog);
		requestFocus(null);
	}

	private void empty(final @NonNull List<RecycleBinItem> items) {
		if (gallery == null) return;
		RecycleBinGalleryWidget shownGallery = gallery;
		shownGallery.clear();

		CompletableFuture.runAsync(() -> {
			List<RecycleBinItem> failed = items.stream()
					.filter(item -> !RecycleBin.deletePermanently(item))
					.toList();
			if (failed.isEmpty()) return;

			MINECRAFT.execute(() -> {
				shownGallery.reload();
				DeleteScreenshot.showFailureToast(failed.getFirst().name());
			});
		});
	}

	// dialog

	private boolean hideDialog() {
		if (dialog == null) return false;
		root().remove(dialog);
		dialog = null;
		setCoveredDisabled(false);
		return true;
	}

	/** What the dialog covers must not be reached with Tab, nor pressed with Enter. */
	private void setCoveredDisabled(final boolean disabled) {
		if (gallery != null) gallery.setDisabled(disabled);
		if (bottomBar != null) bottomBar.setDisabled(disabled);
	}

	// Escape never reaches the elements (FlexScreen closes the screen first), so the menu and the dialog get it here
	@Override
	public boolean keyPressed(final @NonNull KeyEvent event) {
		if (event.isEscape() && (RightClickMenu.closeIn(root()) || hideDialog())) {
			return true;
		}
		if (event.key() == InputConstants.KEY_F5 && dialog == null && gallery != null) {
			gallery.reload();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		// the states of the restored screenshots, and the sort order
		ScreenshotManager.save();
		super.onClose();
		Config.CONFIG.trySave();
	}
}
