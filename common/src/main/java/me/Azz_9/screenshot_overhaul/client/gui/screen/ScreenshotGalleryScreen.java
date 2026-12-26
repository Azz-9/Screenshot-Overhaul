package me.Azz_9.screenshot_overhaul.client.gui.screen;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexElement;
import me.azz_9.flex_lib.client.component.FlexNode;
import me.azz_9.flex_lib.client.component.ScreenGeometry;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.content.ScreenshotEntryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.FullViewWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.ScreenshotGalleryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.toasts.CustomToastId;
import me.Azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

public class ScreenshotGalleryScreen extends AbstractGalleryScreen {

	private static final int MARGIN = 10;

	private @Nullable ScreenshotGalleryWidget gallery;
	/** The full view overlay while a screenshot is open, null otherwise. It lives in the root only while open. */
	private @Nullable FullViewWidget fullView;

	public ScreenshotGalleryScreen(@Nullable Screen parent) {
		super(Component.translatable("screenshot_overhaul.narrator.screenshot_gallery"), parent);
	}

	@Override
	protected void onInitContent(final @NonNull Div content) {
		FlexButton panoramasButton = new FlexButton();
		panoramasButton.addText("screenshot_overhaul.options.panoramas");
		Clicks.onPress(panoramasButton, () ->
				MINECRAFT.gui.setScreen(new PanoramaGalleryScreen(this)));
		panoramasButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(160))
				.set(StyleProperties.HEIGHT, Length.px(20))
				// only the gallery gives way when its content is taller than the screen
				.set(StyleProperties.FLEX_SHRINK, 0f)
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

		content.addAll(panoramasButton, gallery);

		// the root starts empty each time the screen is initialized
		fullView = null;
		ScreenshotList.setOnChangeListener(_ -> refresh(false));
	}

	@Override
	public void removed() {
		// the listener is global: a closed screen must not keep refreshing
		ScreenshotList.setOnChangeListener(_ -> {
		});
		super.removed();
	}

	private void refresh(final boolean clearCache) {
		if (gallery == null) return;

		// the neighbours are found before the screenshot of the full view goes away
		Screenshot current = fullView != null ? fullView.getCurrentScreenshot() : null;
		Screenshot next = current != null ? gallery.getNextVisibleScreenshot(current).orElse(null) : null;
		Screenshot previous = current != null ? gallery.getPreviousVisibleScreenshot(current).orElse(null) : null;

		gallery.refresh(clearCache, () -> {
			// a focused name field whose entry is gone would keep the keystrokes
			if (focusedElement() instanceof NameWidget name && !ScreenGeometry.isRendered(name)) {
				requestFocus(null);
			}
			if (current != null) refreshFullView(current, next, previous);
		});
	}

	/** Makes the full view follow the refreshed gallery: {@code current} was shown before the refresh. */
	private void refreshFullView(
			final @NonNull Screenshot current,
			final @Nullable Screenshot next,
			final @Nullable Screenshot previous
	) {
		if (gallery == null || fullView == null) return;

		Screenshot shown = gallery.find(current);
		if (shown == null && next != null) shown = gallery.find(next);
		if (shown == null && previous != null) shown = gallery.find(previous);

		if (shown == null || !shown.file().exists()) {
			closeFullView();
		} else if (shown != fullView.getCurrentScreenshot()) {
			// the metadata panel must edit the object of the entry, else its edits are not saved
			fullView.show(shown);
		} else {
			fullView.refreshNavButtons();
		}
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
				gallery::getPreviousVisibleScreenshot
		);
		setCoveredDisabled(true);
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
		setCoveredDisabled(false);
		requestFocus(null);
	}

	/** What the full view covers must not be reached with Tab, nor pressed with Enter. */
	private void setCoveredDisabled(final boolean disabled) {
		for (FlexNode node : root().children()) {
			if (node instanceof FlexElement element && element != fullView) element.setDisabled(disabled);
		}
	}

	private void onFullViewScreenshotChanged(final @NonNull Screenshot screenshot) {
		if (gallery != null) gallery.preloadAround(screenshot);
	}

	private void onDeleteRequested(final @NonNull Screenshot screenshot) {
		if (gallery == null) return;

		// the neighbours are found before the entry goes away
		Screenshot next = gallery.getNextVisibleScreenshot(screenshot).orElse(null);
		Screenshot replacement = next != null ? next : gallery.getPreviousVisibleScreenshot(screenshot).orElse(null);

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

	// Escape never reaches the elements (FlexScreen closes the screen first), so the menu and the full view get it here
	@Override
	public boolean keyPressed(final @NonNull KeyEvent event) {
		if (event.isEscape() && RightClickMenu.closeIn(root())) {
			return true;
		}
		if (event.key() == InputConstants.KEY_F5 && fullView == null && !isUnsavedDialogShown()) {
			refresh(true);
			return true;
		}
		if (fullView != null && event.isEscape()) {
			fullView.handleEscape();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void onSave() {
		super.onSave();
		// "Save and quit" does not go through onClose(): the renamed paths must be written here
		ScreenshotManager.save();
		ConfigFlexLib.CONFIG.trySave();
	}

	@Override
	public void onClose() {
		ScreenshotManager.save();
		super.onClose();
		ConfigFlexLib.CONFIG.trySave();
	}
}
