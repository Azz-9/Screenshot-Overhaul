package me.Azz_9.screenshot_overhaul.client.guiFlexLib.screen;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;
import me.Azz_9.flex_lib.client.gui.style.properties.FlexDirection;
import me.Azz_9.screenshot_overhaul.client.gui.components.toasts.CustomToastId;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.FullViewWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.ScreenshotGalleryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content.ScreenshotEntryWidget;
import me.Azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

public class ScreenshotGalleryScreen extends AbstractSavableScreen {

	private static final int MARGIN = 10;

	private @Nullable ScreenshotGalleryWidget gallery;
	/** The full view overlay while a screenshot is open, null otherwise. It lives in the root only while open. */
	private @Nullable FullViewWidget fullView;

	public ScreenshotGalleryScreen(@Nullable Screen parent) {
		super(Component.translatable("screenshot_overhaul.narrator.screenshot_gallery"), parent);
	}

	@Override
	protected void onInit() {
		root().declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

		FlexButton panoramasButton = new FlexButton();
		panoramasButton.addText("screenshot_overhaul.options.panoramas");
		panoramasButton.events().addEventListener(EventType.MOUSE_DOWN, _ ->
				MINECRAFT.gui.setScreen(new PanoramaGalleryScreen(this)));
		panoramasButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(160))
				.set(StyleProperties.HEIGHT, Length.px(20))
				.set(StyleProperties.MARGIN, Sides.of(Length.px(MARGIN / 2.0f), Length.zero()))
				.set(StyleProperties.MARGIN_LEFT, Length.px(MARGIN));

		gallery = new ScreenshotGalleryWidget(
				this::setTrackedItems,
				this::openFullView,
				this::onDeleteRequested,
				getClass());
		gallery.declaredStyle()
				.set(StyleProperties.MARGIN, Sides.of(Length.zero(), Length.px(MARGIN)))
				.set(StyleProperties.FLEX_GROW, 1f);

		root().addAll(panoramasButton, gallery);
		super.onInit();
	}

	// full view

	private void openFullView(final @NonNull Screenshot screenshot) {
		if (gallery == null || fullView != null || !screenshot.file().exists()) return;

		fullView = new FullViewWidget(
				screenshot,
				this::onFullViewScreenshotChanged,
				this::onDeleteRequested,
				this::closeFullView,
				() -> requestFocus(null),
				gallery::getNextVisibleScreenshot,
				gallery::getPreviousVisibleScreenshot);
		// added last, so it is painted over everything, the bottom bar included
		root().add(fullView);
		// the search bar must not keep receiving the keystrokes
		requestFocus(null);

		gallery.preloadAround(screenshot);
	}

	private void closeFullView() {
		if (fullView == null) return;
		root().remove(fullView);
		fullView = null;
		requestFocus(null);
	}

	private void onFullViewScreenshotChanged(final @NonNull Screenshot screenshot) {
		if (gallery != null) gallery.preloadAround(screenshot);
	}

	private void onDeleteRequested(final @NonNull Screenshot screenshot) {
		if (gallery == null) return;

		// the neighbours are found before the entry goes away
		Screenshot next = gallery.getNextVisibleScreenshot(screenshot);
		Screenshot replacement = next != null ? next : gallery.getPreviousVisibleScreenshot(screenshot);

		ScreenshotEntryWidget removedEntry = gallery.removeEntry(screenshot);

		if (fullView != null) {
			if (!fullView.getCurrentScreenshot().equals(screenshot)) {
				fullView.refreshNavButtons();
			} else if (replacement != null && replacement.file().exists()) {
				fullView.show(replacement);
				gallery.preloadAround(replacement);
			} else {
				closeFullView();
			}
		}

		CompletableFuture.runAsync(() -> {
			if (DeleteScreenshot.delete(screenshot)) {
				return;
			}
			MINECRAFT.execute(() -> {
				// rollback: the same entry goes back in, with its pending edits
				if (gallery != null && removedEntry != null) gallery.restoreEntry(removedEntry);
				SystemToast.add(
						MINECRAFT.gui.toastManager(),
						CustomToastId.SCREENSHOT_DELETE_FAILED,
						Component.translatable("screenshot_overhaul.delete_failed.title"),
						Component.translatable("screenshot_overhaul.delete_failed.message", screenshot.file().getName())
				);
			});
		});
	}

	// Escape never reaches the elements (FlexScreen closes the screen first), so the full view gets it here
	@Override
	public boolean keyPressed(final @NonNull KeyEvent event) {
		if (fullView != null && event.isEscape()) {
			fullView.handleEscape();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected synchronized void onSave() {
		super.onSave();
		// "Save and quit" does not go through onClose(): the renamed paths must be written here
		ScreenshotManager.save();
	}

	@Override
	public void onClose() {
		ScreenshotManager.save();
		super.onClose();
	}
}
