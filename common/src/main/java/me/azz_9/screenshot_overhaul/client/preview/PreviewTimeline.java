package me.azz_9.screenshot_overhaul.client.preview;

import net.minecraft.util.Ease;

import java.util.function.LongSupplier;

/** When the preview slides in, stays in place, then slides out. It is over until {@link #start}. */
final class PreviewTimeline {

	static final int SLIDE_DURATION = 400;
	static final int HOLD_DURATION = 5000;

	private static final int HOLD_END = SLIDE_DURATION + HOLD_DURATION;

	private static final long NOT_PAUSED = -1;

	private final LongSupplier clock;
	private long startTime;
	private long pausedElapsed = NOT_PAUSED;

	/** @param clock the current time, in milliseconds */
	PreviewTimeline(final LongSupplier clock) {
		this.clock = clock;
		this.startTime = clock.getAsLong() - HOLD_END - SLIDE_DURATION - 1;
	}

	void start() {
		startTime = clock.getAsLong();
		pausedElapsed = NOT_PAUSED;
	}

	/** Not while it slides in. */
	void pause() {
		if (!isPaused() && elapsed() >= SLIDE_DURATION) pausedElapsed = elapsed();
	}

	void resume() {
		if (!isPaused()) return;
		startTime = clock.getAsLong() - pausedElapsed;
		pausedElapsed = NOT_PAUSED;
	}

	/** Slides out now. */
	void dismiss() {
		startTime = clock.getAsLong() - HOLD_END;
		pausedElapsed = NOT_PAUSED;
	}

	boolean isPaused() {
		return pausedElapsed != NOT_PAUSED;
	}

	boolean isSlidingOut() {
		return elapsed() >= HOLD_END;
	}

	boolean isOver() {
		return elapsed() > HOLD_END + SLIDE_DURATION;
	}

	/** How far the preview is from its place: 0 when it is there, 1 when it is out of the screen. */
	float slideOut() {
		long elapsed = elapsed();
		if (elapsed < SLIDE_DURATION) {
			return 1f - Ease.outQuad(elapsed / (float) SLIDE_DURATION);
		}
		if (elapsed < HOLD_END || isPaused()) return 0f;
		return Ease.inQuad(Math.min((elapsed - HOLD_END) / (float) SLIDE_DURATION, 1f));
	}

	/** What is left of the time in place, from 1 to 0. */
	float remaining() {
		return Math.clamp(1f - (elapsed() - SLIDE_DURATION) / (float) HOLD_DURATION, 0f, 1f);
	}

	private long elapsed() {
		return isPaused() ? pausedElapsed : clock.getAsLong() - startTime;
	}
}
