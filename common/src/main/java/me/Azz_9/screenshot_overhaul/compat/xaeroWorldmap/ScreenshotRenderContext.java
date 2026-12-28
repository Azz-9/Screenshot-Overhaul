package me.Azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRenderer;

public class ScreenshotRenderContext {
	@SuppressWarnings("NullAway.Init") // set before each render
	public MultiTextureRenderTypeRenderer textureRenderer;
	public double userScale;
}
