package me.Azz_9.screenshot_overhaul.client.screenshot;

/** Gives the tests of the other packages access to {@link ScreenshotLibrary#reset}. */
public final class ScreenshotLibraryReset {

	private ScreenshotLibraryReset() {
	}

	public static void reset() {
		ScreenshotLibrary.reset();
	}
}
