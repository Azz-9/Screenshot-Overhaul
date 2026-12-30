package me.Azz_9.screenshot_overhaul.client;

import net.minecraft.util.Ease;

import java.util.function.LongSupplier;

/** The white flash that follows a screenshot. */
public final class ScreenshotFlash {

	static final int DURATION = 1000;

	private final LongSupplier clock;
	private long startTime = -DURATION;

	/** @param clock the current time, in milliseconds */
	public ScreenshotFlash(final LongSupplier clock) {
		this.clock = clock;
	}

	public void start() {
		startTime = clock.getAsLong();
	}

	/** From 1 when it starts to 0 when it is over. */
	public float opacity() {
		long elapsed = clock.getAsLong() - startTime;
		return elapsed < DURATION ? 1 - Ease.outCubic((float) elapsed / DURATION) : 0;
	}
}
