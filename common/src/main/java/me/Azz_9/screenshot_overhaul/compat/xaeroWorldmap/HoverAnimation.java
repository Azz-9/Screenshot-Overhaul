package me.Azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import java.util.function.LongSupplier;

/** The growth of a screenshot of the map while the mouse is on it. It can turn back before its end. */
final class HoverAnimation {

	static final long DURATION = 150;

	private final LongSupplier clock;
	private long startTime;
	private boolean hovered;

	/** @param clock the current time, in milliseconds */
	HoverAnimation(final LongSupplier clock) {
		this.clock = clock;
		this.startTime = clock.getAsLong() - DURATION;
	}

	void setHovered(final boolean nowHovered) {
		if (nowHovered == hovered) return;
		// starts from the current progress
		float alreadyDone = nowHovered ? progress() : 1f - progress();
		hovered = nowHovered;
		startTime = clock.getAsLong() - (long) (alreadyDone * DURATION);
	}

	/** From 0 without the mouse to 1 with it. */
	float progress() {
		float t = (float) (clock.getAsLong() - startTime) / DURATION;
		return hovered ? Math.min(1f, t) : Math.max(0f, 1f - t);
	}

	/** Whether nothing is left of it. */
	boolean isDone() {
		return !hovered && progress() == 0f;
	}
}
