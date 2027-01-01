package me.azz_9.screenshot_overhaul.client.preview;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

import me.azz_9.screenshot_overhaul.client.Colors;
import me.azz_9.screenshot_overhaul.client.ScreenshotDrawHelper;
import me.azz_9.screenshot_overhaul.client.cache.ScreenshotTextureCache;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot;
import me.azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.azz_9.screenshot_overhaul.client.texture.ScreenshotTexture;

public class ScreenshotPreview {

	public static final int PREVIEW_WIDTH = 150;
	private static final int MARGIN = 19;
	public static final int BAR_HEIGHT = 3;
	private static final int SHADOW_OFFSET = 3;

	private static @Nullable ScreenshotTexture screenshotTexture;
	private static @Nullable File screenshotFile;
	private static @Nullable String panoramaUuid;

	private static final PreviewTimeline timeline = new PreviewTimeline(System::currentTimeMillis);
	private static final OverlayFade overlayFade = new OverlayFade(System::currentTimeMillis);

	private static @Nullable Runnable onScreenshotSet;

	public static void setOnScreenshotSet(@Nullable Runnable listener) {
		onScreenshotSet = listener;
	}

	// pause / resume

	public static void pause() {
		timeline.pause();
	}

	public static void resume() {
		timeline.resume();
	}

	public static void dismiss() {
		timeline.dismiss();
	}

	// hover progress

	public static void setHovered(boolean hovered) {
		overlayFade.setHovered(hovered);
	}

	public static float getHoverProgress() {
		return overlayFade.progress();
	}

	// render

	public static void render(GuiGraphicsExtractor graphics) {
		if (screenshotTexture == null || !screenshotTexture.isReady()) return;

		if (timeline.isOver()) {
			if (!timeline.isPaused()) screenshotTexture = null;
			return;
		}

		int screenW = MINECRAFT.getWindow().getGuiScaledWidth();
		int screenH = MINECRAFT.getWindow().getGuiScaledHeight();

		int previewH = getPreviewHeight();

		int x = getX(screenW);
		int y = getY(screenH);

		// Shadow
		graphics.fill(
				x + SHADOW_OFFSET, y + SHADOW_OFFSET,
				x + PREVIEW_WIDTH + SHADOW_OFFSET, y + previewH + SHADOW_OFFSET,
				Colors.BLACK_SEMI_TRANSPARENT
		);

		// Image
		ScreenshotDrawHelper.drawCover(graphics, screenshotTexture, x, y, PREVIEW_WIDTH, previewH);

		int barY = y + previewH - BAR_HEIGHT;
		// Barre de progression (temps restant)
		graphics.fill(x, barY, x + (int) (PREVIEW_WIDTH * timeline.remaining()), barY + BAR_HEIGHT, Colors.WHITE);
	}

	public static void setScreenshot(File file) {
		screenshotFile = file;
		panoramaUuid = null;

		MINECRAFT.execute(() -> {
			screenshotTexture = ScreenshotTextureCache.getThumbnail(file.toPath());
			screenshotTexture.whenReady((_, _) -> {
				timeline.start();
				if (onScreenshotSet != null) {
					onScreenshotSet.run();
				}
			});
		});
	}

	public static void setPanorama(File file, String uuid) {
		setScreenshot(file);
		panoramaUuid = uuid;
	}

	public static int getX(int screenW) {
		float slideOffset = (PREVIEW_WIDTH + MARGIN) * timeline.slideOut();
		return (int) switch (Config.previewPlacement.value()) {
			case TOP_LEFT, BOTTOM_LEFT -> MARGIN - slideOffset;
			case TOP_RIGHT, BOTTOM_RIGHT -> screenW - PREVIEW_WIDTH - MARGIN + slideOffset;
		};
	}

	public static int getY(int screenH) {
		int previewH = getPreviewHeight();
		return switch (Config.previewPlacement.value()) {
			case TOP_LEFT, TOP_RIGHT -> MARGIN;
			case BOTTOM_LEFT, BOTTOM_RIGHT -> screenH - previewH - MARGIN;
		};
	}

	public static int getPreviewHeight() {
		if (screenshotTexture == null) return 0;
		return Math.min(
				Math.round(PREVIEW_WIDTH * screenshotTexture.height() / (float) screenshotTexture.width()),
				MINECRAFT.getWindow().getGuiScaledHeight() - MARGIN * 2
		);
	}

	public static boolean isVisible() {
		return screenshotTexture != null;
	}

	public static boolean isSlidingOut() {
		return timeline.isSlidingOut();
	}

	public static void copyCurrentScreenshot() {
		if (screenshotFile != null) {
			CopyScreenshot.copyToClipboardWithToastError(screenshotFile, null, null);
		}
	}

	public static void deleteCurrentScreenshot() {
		if (screenshotFile != null) {
			if (panoramaUuid != null) {
				List<Panorama> panoramas = ScreenshotLibrary.list().getPanoramas();
				for (int i = panoramas.size() - 1; i >= 0; i--) {
					if (panoramas.get(i).uuid().toString().equals(panoramaUuid)) {
						Panorama panorama = panoramas.get(i);
						deleteAsync(panorama.folderName(), () -> DeleteScreenshot.deletePanorama(panorama));
						break;
					}
				}
			} else {
				File file = screenshotFile;
				deleteAsync(file.getName(), () -> DeleteScreenshot.delete(file));
			}
		}
	}

	/** Off the render thread: moving a file to a recycle bin on another drive copies it. */
	private static void deleteAsync(String name, BooleanSupplier deletion) {
		CompletableFuture.runAsync(() -> {
			if (!deletion.getAsBoolean()) {
				MINECRAFT.execute(() -> DeleteScreenshot.showFailureToast(name));
			}
		});
	}
}
