package me.azz_9.screenshot_overhaul.client.preview;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.config.Config.PreviewPlacement;
import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

/** Without an image, which needs the graphics card: the preview has no height. */
class ScreenshotPreviewTest extends GameTestSupport {

	/** At the end of the time it stays in place, and paused there. */
	@BeforeEach
	void pausePreview() {
		ScreenshotPreview.dismiss();
		ScreenshotPreview.pause();
	}

	@Test
	void thePreviewIsInItsCorner() {
		assertPosition(PreviewPlacement.TOP_LEFT, 19, 19);
		assertPosition(PreviewPlacement.TOP_RIGHT, 1000 - 150 - 19, 19);
		assertPosition(PreviewPlacement.BOTTOM_LEFT, 19, 500 - 19);
		assertPosition(PreviewPlacement.BOTTOM_RIGHT, 1000 - 150 - 19, 500 - 19);
	}

	private static void assertPosition(final PreviewPlacement placement, final int x, final int y) {
		Config.previewPlacement.setValue(placement);
		assertEquals(x, ScreenshotPreview.getX(1000), placement + " x");
		assertEquals(y, ScreenshotPreview.getY(500), placement + " y");
	}
}
