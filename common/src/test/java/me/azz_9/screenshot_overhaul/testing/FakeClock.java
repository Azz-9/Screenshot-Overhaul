package me.azz_9.screenshot_overhaul.testing;

import java.util.function.LongSupplier;

/** A clock that only moves when it is told to, in milliseconds. */
public final class FakeClock implements LongSupplier {

	private long now = 1_798_000_000_000L;

	@Override
	public long getAsLong() {
		return now;
	}

	public void advance(final long milliseconds) {
		now += milliseconds;
	}
}
