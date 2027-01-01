package me.azz_9.screenshot_overhaul.client.renderState;


import java.util.ArrayList;
import java.util.List;

public class PanoramaThumbnailRenderQueue {
	private static final List<PanoramaThumbnailRenderState> QUEUE = new ArrayList<>();

	public static void enqueue(PanoramaThumbnailRenderState state) {
		QUEUE.add(state);
	}

	public static List<PanoramaThumbnailRenderState> drain() {
		List<PanoramaThumbnailRenderState> copy = List.copyOf(QUEUE);
		QUEUE.clear();
		return copy;
	}
}
