package me.azz_9.screenshot_overhaul.client.gui.screen;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.ScreenGeometry;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.PanoramaGalleryWidget;
import me.azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.content.PanoramaEntryWidget;
import me.azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.azz_9.screenshot_overhaul.client.panorama.PanoramaHolder;
import me.azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;

public class PanoramaGalleryScreen extends AbstractGalleryScreen {

	private static final int MARGIN = 10;

	private @Nullable PanoramaGalleryWidget gallery;

	public PanoramaGalleryScreen(@Nullable Screen parent) {
		super(Component.translatable("screenshot_overhaul.options.panoramas"), parent);
	}

	@Override
	protected void onInitContent(final Div content) {
		gallery = new PanoramaGalleryWidget(
				this::setTrackedItems,
				PanoramaHolder::usePanoramaAsync,
				this::onDeleteRequested,
				PanoramaHolder::resetToDefaultAsync,
				getClass()
		);
		gallery.declaredStyle()
				.set(StyleProperties.MARGIN, Sides.of(Length.px(MARGIN), Length.px(MARGIN), Length.zero(), Length.px(MARGIN)))
				.set(StyleProperties.FLEX_GROW, 1f);

		content.add(gallery);

		ScreenshotLibrary.list().setOnChangeListener(_ -> refresh(false));
	}

	@Override
	public void removed() {
		// the listener is global: a closed screen must not keep refreshing
		ScreenshotLibrary.list().setOnChangeListener(_ -> {
		});
		super.removed();
	}

	private void refresh(final boolean clearCache) {
		if (gallery == null) return;

		gallery.refresh(clearCache, () -> {
			// a focused name field whose entry is gone would keep the keystrokes
			if (focusedElement() instanceof NameWidget name && !ScreenGeometry.isRendered(name)) {
				requestFocus(null);
			}
		});
	}

	private void onDeleteRequested(final Panorama panorama) {
		if (gallery == null) return;

		PanoramaEntryWidget removedEntry = gallery.removeEntry(panorama);

		CompletableFuture.runAsync(() -> {
			if (DeleteScreenshot.deletePanorama(panorama)) {
				return;
			}
			MINECRAFT.execute(() -> {
				// rollback: the same entry goes back in, with its pending edits
				if (gallery != null && removedEntry != null) gallery.restoreEntry(removedEntry);
				DeleteScreenshot.showFailureToast(panorama.folderName());
			});
		});
	}

	// input

	@Override
	public boolean keyPressed(final KeyEvent event) {
		// Escape never reaches the elements (FlexScreen closes the screen first), so the menu gets it here
		if (event.isEscape() && RightClickMenu.closeIn(root())) {
			return true;
		}
		if (event.key() == InputConstants.KEY_F5 && !isUnsavedDialogShown()) {
			refresh(true);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void onSave() {
		super.onSave();
		// "Save and quit" does not go through onClose()
		ScreenshotLibrary.states().save();
		Config.CONFIG.trySave();
	}

	@Override
	public void onClose() {
		ScreenshotLibrary.states().save();
		super.onClose();
		Config.CONFIG.trySave();
	}
}
