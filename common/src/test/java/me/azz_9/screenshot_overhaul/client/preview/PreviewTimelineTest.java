package me.azz_9.screenshot_overhaul.client.preview;

import static org.junit.jupiter.api.Assertions.*;
import static me.azz_9.screenshot_overhaul.client.preview.PreviewTimeline.HOLD_DURATION;
import static me.azz_9.screenshot_overhaul.client.preview.PreviewTimeline.SLIDE_DURATION;

import org.junit.jupiter.api.Test;

import me.azz_9.screenshot_overhaul.testing.FakeClock;

class PreviewTimelineTest {

	private final FakeClock clock = new FakeClock();
	private final PreviewTimeline timeline = new PreviewTimeline(clock);

	private void startAndAdvance(final long milliseconds) {
		timeline.start();
		clock.advance(milliseconds);
	}

	@Test
	void nothingIsShownBeforeTheFirstScreenshot() {
		assertTrue(timeline.isOver());
	}

	@Test
	void thePreviewSlidesInThenStaysThenSlidesOut() {
		timeline.start();
		assertEquals(1, timeline.slideOut());

		clock.advance(SLIDE_DURATION / 2);
		float halfway = timeline.slideOut();
		assertTrue(halfway > 0 && halfway < 1);

		clock.advance(SLIDE_DURATION / 2);
		assertEquals(0, timeline.slideOut());

		clock.advance(HOLD_DURATION - 1);
		assertEquals(0, timeline.slideOut());
		assertFalse(timeline.isSlidingOut());

		clock.advance(1);
		assertTrue(timeline.isSlidingOut());

		clock.advance(SLIDE_DURATION);
		assertEquals(1, timeline.slideOut());
		assertFalse(timeline.isOver());

		clock.advance(1);
		assertTrue(timeline.isOver());
	}

	@Test
	void theBarOnlyFollowsTheTimeInPlace() {
		startAndAdvance(SLIDE_DURATION / 2);
		assertEquals(1, timeline.remaining());

		clock.advance(SLIDE_DURATION / 2 + HOLD_DURATION / 4);
		assertEquals(0.75f, timeline.remaining());

		clock.advance(HOLD_DURATION);
		assertEquals(0, timeline.remaining());
	}

	@Test
	void theTimeStopsWhilePaused() {
		startAndAdvance(SLIDE_DURATION + HOLD_DURATION / 2);
		timeline.pause();

		clock.advance(HOLD_DURATION * 10L);
		timeline.pause();
		assertEquals(0.5f, timeline.remaining());
		assertEquals(0, timeline.slideOut());

		timeline.resume();
		assertEquals(0.5f, timeline.remaining());
		clock.advance(HOLD_DURATION / 2);
		assertTrue(timeline.isSlidingOut());
	}

	@Test
	void thePreviewIsNotPausedWhileItSlidesIn() {
		startAndAdvance(SLIDE_DURATION - 1);
		timeline.pause();
		assertFalse(timeline.isPaused());
	}

	@Test
	void aDismissedPreviewSlidesOutAtOnce() {
		startAndAdvance(SLIDE_DURATION);
		timeline.pause();
		timeline.dismiss();

		assertTrue(timeline.isSlidingOut());
		clock.advance(SLIDE_DURATION + 1);
		assertTrue(timeline.isOver());
	}

	@Test
	void anotherScreenshotStartsAgain() {
		startAndAdvance(SLIDE_DURATION);
		timeline.pause();
		timeline.start();

		assertFalse(timeline.isPaused());
		assertEquals(1, timeline.slideOut());
	}
}
