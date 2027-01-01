package me.azz_9.screenshot_overhaul.client.renderState;


import me.azz_9.screenshot_overhaul.client.texture.PanoramaCubeMap;

public record PanoramaThumbnailRenderState(
		int x, int y, int width, int height,
		float pitch, float yaw,
		PanoramaCubeMap cubeMap
) {
}
