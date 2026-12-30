package me.Azz_9.screenshot_overhaul.client.preview;

import net.minecraft.util.Ease;

import java.util.function.LongSupplier;

/** The fade of the buttons over the preview, while the mouse is on it. It can turn back before its end. */
final class OverlayFade {

	static final int DURATION = 200;

	private final LongSupplier clock;
	private boolean hovered;
	private long startTime;
	private float startProgress;

	/** @param clock the current time, in milliseconds */
	OverlayFade(final LongSupplier clock) {
		this.clock = clock;
	}

	void setHovered(final boolean nowHovered) {
		if (nowHovered == hovered) return;
		startProgress = progress();
		startTime = clock.getAsLong();
		hovered = nowHovered;
	}

	/** From 0 without the mouse to 1 with it. */
	float progress() {
		float t = (clock.getAsLong() - startTime) / (float) DURATION;
		if (t >= 1f) return hovered ? 1f : 0f;
		return hovered
				? startProgress + (1f - startProgress) * Ease.outQuad(t)
				: startProgress * (1f - Ease.inQuad(t));
	}
}
