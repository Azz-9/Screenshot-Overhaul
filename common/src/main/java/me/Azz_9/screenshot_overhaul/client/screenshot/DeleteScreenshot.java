package me.Azz_9.screenshot_overhaul.client.screenshot;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.NonNull;

import java.io.File;
import java.nio.file.Files;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.gui.components.toasts.CustomToastId;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBin;

/** Moves the screenshots to the {@link RecycleBin}, or deletes them for good when the user does not want it. */
public class DeleteScreenshot {
	public static boolean delete(@NonNull Screenshot screenshot) {
		return Config.useRecycleBin.value() ? RecycleBin.recycle(screenshot) : deletePermanently(screenshot);
	}

	private static boolean deletePermanently(@NonNull Screenshot screenshot) {
		try {
			Files.delete(screenshot.file().toPath());
			ScreenshotManager.remove(screenshot.pathRelativeToScreenshotDir());
			ScreenshotLogger.info("Screenshot " + screenshot.pathRelativeToScreenshotDir() + " was deleted.");
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not delete screenshot: " + screenshot.pathRelativeToScreenshotDir() + " " + e);
			return false;
		}
	}

	public static boolean delete(@NonNull File file) {
		return delete(new Screenshot(file, Metadata.empty()));
	}

	public static boolean deletePanorama(@NonNull Panorama panorama) {
		return Config.useRecycleBin.value() ? RecycleBin.recycle(panorama) : deletePanoramaPermanently(panorama);
	}

	/** Tells the user that {@code name} could not be deleted. Call it on the render thread. */
	public static void showFailureToast(@NonNull String name) {
		SystemToast.add(
				MINECRAFT.gui.toastManager(),
				CustomToastId.SCREENSHOT_DELETE_FAILED,
				Component.translatable("screenshot_overhaul.delete_failed.title"),
				Component.translatable("screenshot_overhaul.delete_failed.message", name)
		);
	}

	private static boolean deletePanoramaPermanently(@NonNull Panorama panorama) {
		try {
			// delete each faces
			for (Screenshot face : panorama.presentFaces()) {
				deletePermanently(face);
			}
			// try deleting the folder if it's empty
			Files.delete(panorama.folder().toPath());
			ScreenshotManager.remove(panorama.pathRelativeToScreenshotDir());

			ScreenshotLogger.info("Panorama " + panorama.pathRelativeToScreenshotDir() + " was deleted.");
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not delete panorama: " + panorama.pathRelativeToScreenshotDir() + " " + e);
			return false;
		}
	}
}
