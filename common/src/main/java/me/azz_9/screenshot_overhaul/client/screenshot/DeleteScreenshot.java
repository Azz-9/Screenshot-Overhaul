package me.azz_9.screenshot_overhaul.client.screenshot;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;

import me.azz_9.screenshot_overhaul.ScreenshotLogger;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.gui.components.toasts.CustomToastId;
import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBin;
import me.azz_9.screenshot_overhaul.utils.PathUtils;

/** Moves the screenshots to the {@link RecycleBin}, or deletes them for good when the user does not want it. */
public class DeleteScreenshot {
	public static boolean delete(Screenshot screenshot) {
		return Config.useRecycleBin.value() ? RecycleBin.recycle(screenshot) : deletePermanently(screenshot);
	}

	private static boolean deletePermanently(Screenshot screenshot) {
		try {
			Files.delete(screenshot.file().toPath());
			ScreenshotLibrary.states().remove(screenshot.pathRelativeToScreenshotDir());
			ScreenshotLogger.info("Screenshot " + screenshot.pathRelativeToScreenshotDir() + " was deleted.");
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not delete screenshot: " + screenshot.pathRelativeToScreenshotDir() + " " + e);
			return false;
		}
	}

	public static boolean delete(File file) {
		return delete(new Screenshot(file, Metadata.empty()));
	}

	public static boolean deletePanorama(Panorama panorama) {
		return Config.useRecycleBin.value() ? RecycleBin.recycle(panorama) : deletePanoramaPermanently(panorama);
	}

	/** Tells the user that {@code name} could not be deleted. Call it on the render thread. */
	public static void showFailureToast(String name) {
		SystemToast.add(
				MINECRAFT.gui.toastManager(),
				CustomToastId.SCREENSHOT_DELETE_FAILED,
				Component.translatable("screenshot_overhaul.delete_failed.title"),
				Component.translatable("screenshot_overhaul.delete_failed.message", name)
		);
	}

	private static boolean deletePanoramaPermanently(Panorama panorama) {
		boolean allDeleted = true;
		for (Screenshot face : panorama.presentFaces()) {
			allDeleted &= deletePermanently(face) || !face.file().exists();
		}
		if (!allDeleted) return false;

		deletePanoramaFolder(panorama);
		ScreenshotLibrary.states().remove(panorama.pathRelativeToScreenshotDir());
		ScreenshotLogger.info("Panorama " + panorama.pathRelativeToScreenshotDir() + " was deleted.");
		return true;
	}

	/** Deletes the folder of {@code panorama}, whose faces are gone, unless it is still useful. */
	public static void deletePanoramaFolder(Panorama panorama) {
		Path folder = panorama.folder().toPath();
		if (PathUtils.isSameDirectory(folder, Config.getAbsoluteScreenshotsDir())) return;
		try {
			Files.delete(folder);
		} catch (DirectoryNotEmptyException _) {
			// the user keeps something else in it
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not delete the folder of the panorama: {}", e.toString());
		}
	}
}
