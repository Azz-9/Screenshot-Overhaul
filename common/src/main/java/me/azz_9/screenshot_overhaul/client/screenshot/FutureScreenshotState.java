package me.azz_9.screenshot_overhaul.client.screenshot;

import org.jspecify.annotations.Nullable;

import me.azz_9.screenshot_overhaul.client.config.Config;

public class FutureScreenshotState {
	public static volatile boolean suppressHud = false;
	public static volatile boolean suppressChat = false;
	public static volatile boolean suppressHand = false;
	public static volatile boolean captureRequested = false;

	public static volatile @Nullable Runnable pendingCapture = null;

	public static void reset() {
		suppressHud = false;
		suppressChat = false;
		suppressHand = false;
		captureRequested = false;
		pendingCapture = null;
	}

	public static boolean shouldRequestScreenshot() {
		return Config.hideHudOnScreenshot.value()
				|| Config.hideChatOnScreenshot.value()
				|| Config.hideHandOnScreenshot.value();
	}
}
