package me.Azz_9.screenshot_overhaul.client.preview;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import me.Azz_9.screenshot_overhaul.testing.FakeClock;

/** The two animations of the preview under the mouse. */
class HoverTest {

	private final FakeClock clock = new FakeClock();

	// ---------------------------------------------------------------- overlay

	@Test
	void theOverlayFollowsTheMouse() {
		OverlayFade fade = new OverlayFade(clock);
		assertEquals(0, fade.progress());

		fade.setHovered(true);
		assertEquals(0, fade.progress());
		clock.advance(OverlayFade.DURATION / 2);
		float halfway = fade.progress();
		assertTrue(halfway > 0 && halfway < 1);
		clock.advance(OverlayFade.DURATION / 2);
		assertEquals(1, fade.progress());

		fade.setHovered(false);
		assertEquals(1, fade.progress());
		clock.advance(OverlayFade.DURATION);
		assertEquals(0, fade.progress());
	}

	@Test
	void theOverlayTurnsBackFromWhereItIs() {
		OverlayFade fade = new OverlayFade(clock);
		fade.setHovered(true);
		clock.advance(OverlayFade.DURATION / 2);
		float halfway = fade.progress();

		fade.setHovered(false);
		assertEquals(halfway, fade.progress());
	}

	private float fadeAfterHalfItsDuration(final int frames) {
		OverlayFade fade = new OverlayFade(clock);
		fade.setHovered(true);
		float progress = 0;
		for (int i = 0; i < frames; i++) {
			clock.advance(OverlayFade.DURATION / 2 / frames);
			progress = fade.progress();
		}
		return progress;
	}

	@Test
	void theOverlayDoesNotDependOnTheFrameRate() {
		assertEquals(fadeAfterHalfItsDuration(2), fadeAfterHalfItsDuration(20), 0.01f);
	}

	// ---------------------------------------------------------------- buttons

	@Test
	void aButtonFollowsTheMouse() {
		ButtonHover hover = new ButtonHover(clock);
		hover.update(false);
		assertEquals(0, hover.progress());

		hover.update(true);
		clock.advance(ButtonHover.DURATION);
		hover.update(true);
		assertEquals(1, hover.progress());

		hover.update(false);
		clock.advance(ButtonHover.DURATION / 2);
		hover.update(false);
		assertTrue(hover.progress() > 0 && hover.progress() < 1);
		clock.advance(ButtonHover.DURATION);
		hover.update(false);
		assertEquals(0, hover.progress());
	}

	@Test
	void aButtonThatIsResetForgetsTheMouse() {
		ButtonHover hover = new ButtonHover(clock);
		hover.update(true);
		clock.advance(ButtonHover.DURATION);
		hover.update(true);

		hover.reset();
		assertEquals(0, hover.progress());
		hover.update(true);
		assertEquals(0, hover.progress(), "it starts again");
	}
}
