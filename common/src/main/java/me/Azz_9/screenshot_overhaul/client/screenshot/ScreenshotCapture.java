package me.Azz_9.screenshot_overhaul.client.screenshot;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.CommonClass;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaFaceContext;
import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.Azz_9.screenshot_overhaul.client.preview.ScreenshotPreview;

/**
 * What the mod does while the game takes a screenshot; the mixins only call it. The steps run on different threads:
 * {@link ScreenshotContext} says what is being taken, and is carried from one to the next.
 */
public final class ScreenshotCapture {

	private ScreenshotCapture() {
	}

	/** Runs {@code capture} at once, or after the next frame if it must be drawn without what the user hides. */
	public static void request(final Runnable capture) {
		if (ScreenshotContext.PANORAMA.get() != null || !FutureScreenshotState.shouldRequestScreenshot()) {
			capture.run();
			return;
		}

		FutureScreenshotState.suppressHud = Config.hideHudOnScreenshot.value();
		FutureScreenshotState.suppressChat = !Config.hideHudOnScreenshot.value() && Config.hideChatOnScreenshot.value();
		FutureScreenshotState.suppressHand = Config.hideHandOnScreenshot.value();
		FutureScreenshotState.captureRequested = true;
		String advancement = ScreenshotContext.ADVANCEMENT.get();
		FutureScreenshotState.pendingCapture = () -> ScreenshotContext.runWithAdvancement(advancement, capture);
	}

	/** Runs {@code grab} after the delay of the config, if the user wants a screenshot of the advancements. */
	public static void onAdvancement(final Identifier advancement, final Runnable grab) {
		if (!Config.grabScreenshotOnAdvancement.value()) return;

		// last segment of the id (e.g. "story/mine_diamond" -> "mine_diamond"), independent of the game language
		String path = advancement.getPath();
		String name = path.substring(path.lastIndexOf('/') + 1);
		CommonClass.runLater(() -> ScreenshotContext.runWithAdvancement(name, grab), Config.advancementScreenshotDelay.value());
	}

	/** Once per screenshot, and once per panorama. */
	public static boolean shouldPlaySound() {
		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();
		return Config.screenshotSound.value() && (face == null || face.faceIndex() == 0);
	}

	// ---------------------------------------------------------------- from one thread to another

	/** {@code callback} with the context of now, whenever it runs. */
	public static <T> Consumer<T> withCurrentContext(final Consumer<T> callback) {
		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();
		if (face != null) return value -> ScreenshotContext.runWithPanoramaFace(face, () -> callback.accept(value));

		String advancement = ScreenshotContext.ADVANCEMENT.get();
		return value -> ScreenshotContext.runWithAdvancement(advancement, () -> callback.accept(value));
	}

	/** {@code task}, which writes the file, with the context of now. The one of the last face ends the panorama. */
	public static Runnable wrapFileTask(final Runnable task) {
		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();
		if (face == null) return task;

		return () -> ScreenshotContext.runWithPanoramaFace(face, () -> {
			try {
				task.run();
			} finally {
				if (face.pendingFaces().decrementAndGet() == 0) {
					ScreenshotContext.capturingPanorama = false;
					ScreenshotLibrary.states().save();
				}
			}
		});
	}

	// ---------------------------------------------------------------- file

	public static File directory() {
		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();
		return face != null ? face.panoramaFolder() : Config.getAbsoluteScreenshotsDir().toFile();
	}

	/** The file of the screenshot in {@code directory}, named after the pattern of the config. */
	public static Path resolveFile(final Path directory) {
		boolean useAdvancementPattern = ScreenshotContext.ADVANCEMENT.get() != null && Config.useAdvancementFileName.value();
		String pattern = useAdvancementPattern ? Config.advancementFileName.value() : Config.screenshotsFileName.value();
		return ScreenshotFileNameParser.resolve(directory, pattern);
	}

	/** Writes {@code image} with its metadata, then shows the preview. */
	public static void write(final NativeImage image, final File file) throws Exception {
		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();

		Metadata metadata = face != null ? MetadataUtils.collect(face.panoramaId(), face.faceIndex()) : MetadataUtils.collect();
		byte[] png = MetadataUtils.injectIntoBytes(toPng(image), metadata);
		Files.createDirectories(file.toPath().getParent());
		Files.write(file.toPath(), png);

		if (Config.showPreview.value()) {
			if (face == null) {
				ScreenshotPreview.setScreenshot(file);
			} else if (face.faceIndex() == 0) {
				ScreenshotPreview.setPanorama(file, face.panoramaId());
			}
		}

		if (face != null) {
			String path = Config.getAbsoluteScreenshotsDir().relativize(file.toPath()).toString();
			ScreenshotLibrary.states().setHiddenFromMap(path, true);
		}
	}

	private static byte[] toPng(final NativeImage image) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (WritableByteChannel channel = Channels.newChannel(bytes)) {
			image.writeToChannel(channel);
		}
		return bytes.toByteArray();
	}
}
