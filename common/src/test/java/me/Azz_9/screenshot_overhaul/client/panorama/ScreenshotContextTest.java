package me.Azz_9.screenshot_overhaul.client.panorama;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class ScreenshotContextTest {

	private final List<String> seen = new ArrayList<>();

	private void run(final String advancement) {
		ScreenshotContext.runWithAdvancement(advancement, () -> seen.add(ScreenshotContext.ADVANCEMENT.get()));
	}

	@Test
	void theAdvancementIsOnlyThereDuringTheTask() {
		run("mine_diamond");
		run(null);

		assertEquals(Arrays.asList("mine_diamond", null), seen);
		assertNull(ScreenshotContext.ADVANCEMENT.get());
	}

	@Test
	void theAdvancementIsForgottenAfterAFailure() {
		assertThrows(IllegalStateException.class, () -> ScreenshotContext.runWithAdvancement("mine_diamond", () -> {
			throw new IllegalStateException();
		}));
		assertNull(ScreenshotContext.ADVANCEMENT.get());
	}
}
