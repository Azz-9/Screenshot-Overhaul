package me.azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

class ScreenshotReaderTest extends GameTestSupport {

	private final ScreenshotReader reader = new ScreenshotReader();

	@Test
	void aScreenshotIsInTheMiddleOfItsBlock() {
		Metadata metadata = Metadata.empty();
		metadata.setX(-3);
		metadata.setZ(8);
		Screenshot screenshot = screenshot("a.png", metadata);

		assertEquals(-2.5, reader.getRenderX(screenshot, null, 0));
		assertEquals(8.5, reader.getRenderZ(screenshot, null, 0));
	}

	@Test
	void aScreenshotCanBeHidden() {
		Screenshot screenshot = screenshot("dir/a.png");
		assertFalse(reader.isHidden(screenshot, null));

		ScreenshotLibrary.states().setHiddenFromMap(screenshot.pathRelativeToScreenshotDir(), true);
		assertTrue(reader.isHidden(screenshot, null));
	}
}
