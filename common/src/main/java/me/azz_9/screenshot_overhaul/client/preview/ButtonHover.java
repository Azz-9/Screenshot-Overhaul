package me.azz_9.screenshot_overhaul.client.preview;

import net.minecraft.util.Ease;

import java.util.function.LongSupplier;

/** The highlight of a button of the preview, while the mouse is on it. */
final class ButtonHover {

	static final int DURATION = 150;

	private static final long NOT_RUNNING = -1;

	private final LongSupplier clock;
	private long startTime = NOT_RUNNING;
	private boolean hovered;
	private float progress;

	/** @param clock the current time, in milliseconds */
	ButtonHover(final LongSupplier clock) {
		this.clock = clock;
	}

	/** To call once per frame. */
	void update(final boolean nowHovered) {
		long now = clock.getAsLong();
		if (nowHovered != hovered) {
			startTime = now;
			hovered = nowHovered;
		}
		if (startTime == NOT_RUNNING) return;

		float t = Math.min(1f, (now - startTime) / (float) DURATION);
		progress = hovered ? Ease.outQuad(t) : 1f - Ease.outQuad(t);
		if (t >= 1f) startTime = NOT_RUNNING;
	}

	void reset() {
		startTime = NOT_RUNNING;
		hovered = false;
		progress = 0f;
	}

	float progress() {
		return progress;
	}
}
