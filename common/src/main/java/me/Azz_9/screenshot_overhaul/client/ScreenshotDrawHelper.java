package me.Azz_9.screenshot_overhaul.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;

import org.joml.Matrix3x2f;

import me.Azz_9.screenshot_overhaul.client.texture.ScreenshotTexture;
import me.Azz_9.screenshot_overhaul.platform.Services;

public final class ScreenshotDrawHelper {

	public static void drawCover(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int boxW, int boxH) {
		drawCover(graphics, texture, x, y, boxW, boxH, Colors.WHITE);
	}

	public static void drawCover(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int boxW, int boxH, int color) {
		ImageFit region = ImageFit.cover(texture.width(), texture.height(), boxW, boxH);
		blit(graphics, texture, x, y, boxW, boxH,
				(float) region.x() / texture.width(), (float) (region.x() + region.width()) / texture.width(),
				(float) region.y() / texture.height(), (float) (region.y() + region.height()) / texture.height(),
				color);
	}

	public static void drawContain(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int boxW, int boxH) {
		drawContain(graphics, texture, x, y, boxW, boxH, Colors.WHITE);
	}

	public static void drawContain(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int boxW, int boxH, int color) {
		ImageFit area = ImageFit.contain(texture.width(), texture.height(), boxW, boxH);
		blit(graphics, texture, x + area.x(), y + area.y(), area.width(), area.height(), 0f, 1f, 0f, 1f, color);
	}

	public static void drawContainCenter(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int boxW, int boxH, int color) {
		drawContain(graphics, texture, x - boxW / 2, y - boxH / 2, boxW, boxH, color);
	}

	// Draw en conservant le ratio exact de l'image
	public static void drawFit(final GuiGraphicsExtractor graphics, final ScreenshotTexture texture, int x, int y, int w, int h) {
		blit(graphics, texture, x, y, w, h, 0f, 1f, 0f, 1f, Colors.WHITE);
	}

	private static void blit(
			final GuiGraphicsExtractor graphics, final ScreenshotTexture texture,
			int x, int y, int w, int h,
			float u0, float u1, float v0, float v1,
			int color
	) {
		DynamicTexture backedTexture = texture.getTexture();
		if (backedTexture == null) return;

		graphics.guiRenderState.addGuiElement(
				new BlitRenderState(
						RenderPipelines.GUI_TEXTURED,
						TextureSetup.singleTexture(backedTexture.getTextureView(), backedTexture.getSampler()),
						new Matrix3x2f(graphics.pose()),
						x, y, x + w, y + h,
						u0, u1,
						v0, v1,
						color,
						Services.PLATFORM.scissorStackPeek(graphics)
				)
		);
	}
}
