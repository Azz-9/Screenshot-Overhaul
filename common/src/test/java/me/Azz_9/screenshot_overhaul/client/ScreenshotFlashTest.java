package me.Azz_9.screenshot_overhaul.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import me.Azz_9.screenshot_overhaul.testing.FakeClock;

class ScreenshotFlashTest {

	private final FakeClock clock = new FakeClock();
	private final ScreenshotFlash flash = new ScreenshotFlash(clock);

	@Test
	void theFlashFadesOut() {
		assertEquals(0, flash.opacity(), "no screenshot yet");

		flash.start();
		assertEquals(1, flash.opacity());

		clock.advance(ScreenshotFlash.DURATION / 4);
		float quarter = flash.opacity();
		assertTrue(quarter > 0 && quarter < 1);

		clock.advance(ScreenshotFlash.DURATION);
		assertEquals(0, flash.opacity());
	}
}
