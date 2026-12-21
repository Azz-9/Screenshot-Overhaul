package me.Azz_9.screenshot_overhaul.client.guiFlexLib.screen;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

import me.Azz_9.flex_lib.client.gui.renderer.ScreenGeometry;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;
import me.Azz_9.flex_lib.client.gui.style.properties.FlexDirection;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery.PanoramaGalleryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.panoramaGallery.content.PanoramaEntryWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.toasts.CustomToastId;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaHolder;
import me.Azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

public class PanoramaGalleryScreen extends AbstractSavableScreen {

	private static final int MARGIN = 10;

	private @Nullable PanoramaGalleryWidget gallery;

	public PanoramaGalleryScreen(@Nullable Screen parent) {
		super(Component.translatable("screenshot_overhaul.options.panoramas"), parent);
	}

	@Override
	protected void onInit() {
		root().declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN);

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

		root().add(gallery);
		super.onInit();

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

		gallery.refresh(clearCache, () -> {
			// a focused name field whose entry is gone would keep the keystrokes
			if (focusedElement() instanceof NameWidget name && !ScreenGeometry.isRendered(name)) {
				requestFocus(null);
			}
		});
	}

	private void onDeleteRequested(final @NonNull Panorama panorama) {
		if (gallery == null) return;

		PanoramaEntryWidget removedEntry = gallery.removeEntry(panorama);

		CompletableFuture.runAsync(() -> {
			if (DeleteScreenshot.deletePanorama(panorama)) {
				return;
			}
			MINECRAFT.execute(() -> {
				// rollback: the same entry goes back in, with its pending edits
				if (gallery != null && removedEntry != null) gallery.restoreEntry(removedEntry);
				SystemToast.add(
						MINECRAFT.gui.toastManager(),
						CustomToastId.SCREENSHOT_DELETE_FAILED,
						Component.translatable("screenshot_overhaul.delete_failed.title"),
						Component.translatable("screenshot_overhaul.delete_failed.message", panorama.folderName())
				);
			});
		});
	}

	// input

	@Override
	public boolean keyPressed(final @NonNull KeyEvent event) {
		// Escape never reaches the elements (FlexScreen closes the screen first), so the menu gets it here
		if (event.isEscape() && RightClickMenu.closeIn(root())) {
			return true;
		}
		if (event.key() == InputConstants.KEY_F5 && !isUnsavedOverlayShown()) {
			refresh(true);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected synchronized void onSave() {
		super.onSave();
		// "Save and quit" does not go through onClose()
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
