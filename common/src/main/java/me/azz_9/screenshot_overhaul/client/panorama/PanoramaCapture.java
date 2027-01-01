package me.azz_9.screenshot_overhaul.client.panorama;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.File;

import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotFileNameParser;

/** What the mod does while the game takes the six screenshots of a panorama; the mixin only calls it. */
public final class PanoramaCapture {

	private PanoramaCapture() {
	}

	/** Before the first face: chooses the folder of the panorama, in {@code directory}. */
	public static void begin(final File directory) {
		File folder = ScreenshotFileNameParser.resolveDirectory(directory.toPath(), Config.panoramaFolderName.value()).toFile();
		ScreenshotContext.capturingPanorama = true;
		ScreenshotContext.PANORAMA.set(new PanoramaCaptureContext(folder));
	}

	/** Before each face. */
	public static void beginFace(final int index) {
		PanoramaCaptureContext panorama = ScreenshotContext.PANORAMA.get();
		if (panorama != null) ScreenshotContext.PANORAMA_FACE.set(new PanoramaFaceContext(panorama, index));
	}

	/**
	 * After the last face. The files may not be written yet.
	 *
	 * @param message what the game says about it
	 * @return what to say instead: the game does not know the folder
	 */
	public static Component end(final Component message) {
		PanoramaCaptureContext panorama = ScreenshotContext.PANORAMA.get();
		ScreenshotContext.PANORAMA.remove();

		if (panorama == null || !(message.getContents() instanceof TranslatableContents contents) || !contents.getKey().equals("screenshot.success")) {
			return message;
		}

		File folder = panorama.panoramaFolder();
		Component link = Component.literal(folder.getName()).withStyle(style -> style
				.withUnderlined(true)
				.withClickEvent(new ClickEvent.OpenFile(folder.getAbsoluteFile())));
		return Component.translatable("screenshot_overhaul.panorama.success", link);
	}
}
