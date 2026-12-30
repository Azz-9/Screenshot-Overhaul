package me.Azz_9.screenshot_overhaul.client.panorama;

import org.jspecify.annotations.Nullable;

public class ScreenshotContext {
	public static boolean capturingPanorama = false;

	public static final ThreadLocal<PanoramaCaptureContext> PANORAMA = new ThreadLocal<>();
	public static final ThreadLocal<PanoramaFaceContext> PANORAMA_FACE = new ThreadLocal<>();
	/** Name of the advancement that triggered the screenshot being taken, if any */
	public static final ThreadLocal<String> ADVANCEMENT = new ThreadLocal<>();

	public static void runWithAdvancement(@Nullable String advancement, Runnable task) {
		if (advancement == null) {
			task.run();
			return;
		}

		ADVANCEMENT.set(advancement);
		try {
			task.run();
		} finally {
			ADVANCEMENT.remove();
		}
	}

	public static void runWithPanoramaFace(PanoramaFaceContext face, Runnable task) {
		PANORAMA_FACE.set(face);
		try {
			task.run();
		} finally {
			PANORAMA_FACE.remove();
		}
	}
}
