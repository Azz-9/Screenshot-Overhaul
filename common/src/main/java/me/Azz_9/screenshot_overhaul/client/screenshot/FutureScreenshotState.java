package me.Azz_9.screenshot_overhaul.client.screenshot;

import org.jspecify.annotations.Nullable;

import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;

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
		return ConfigFlexLib.hideHudOnScreenshot.getValue()
				|| ConfigFlexLib.hideChatOnScreenshot.getValue()
				|| ConfigFlexLib.hideHandOnScreenshot.getValue();
	}
}
