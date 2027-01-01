package me.azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import me.azz_9.screenshot_overhaul.testing.FakeClock;

class HoverAnimationTest {

	private final FakeClock clock = new FakeClock();
	private final HoverAnimation animation = new HoverAnimation(clock);

	@Test
	void theProgressFollowsTheMouse() {
		assertTrue(animation.isDone());

		animation.setHovered(true);
		assertEquals(0, animation.progress());
		assertFalse(animation.isDone());
		clock.advance(HoverAnimation.DURATION * 2);
		assertEquals(1, animation.progress());

		animation.setHovered(false);
		assertEquals(1, animation.progress());
		clock.advance(HoverAnimation.DURATION);
		assertTrue(animation.isDone());
	}

	@Test
	void theAnimationTurnsBackFromWhereItIs() {
		animation.setHovered(true);
		clock.advance(HoverAnimation.DURATION / 5);
		animation.setHovered(false);
		assertEquals(0.2f, animation.progress(), 0.01f);

		clock.advance(HoverAnimation.DURATION / 10);
		animation.setHovered(true);
		assertEquals(0.1f, animation.progress(), 0.01f);
	}
}
