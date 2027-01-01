package me.azz_9.screenshot_overhaul.client.preview;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.azz_9.screenshot_overhaul.client.CommonSprites.COPY_SPRITE;
import static me.azz_9.screenshot_overhaul.client.CommonSprites.DELETE_SPRITE;

import com.mojang.blaze3d.platform.cursor.CursorTypes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import me.azz_9.screenshot_overhaul.client.Colors;

public class ScreenshotPreviewWidget extends AbstractWidget {

	private final ButtonHover copyHover = new ButtonHover(System::currentTimeMillis);
	private final ButtonHover deleteHover = new ButtonHover(System::currentTimeMillis);

	public ScreenshotPreviewWidget(int screenW, int screenH) {
		super(
				ScreenshotPreview.getX(screenW),
				ScreenshotPreview.getY(screenH),
				ScreenshotPreview.PREVIEW_WIDTH,
				ScreenshotPreview.getPreviewHeight(),
				Component.empty()
		);
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		if (!ScreenshotPreview.isVisible()) {
			this.visible = false;
			return;
		}

		if (ScreenshotPreview.isSlidingOut()) {
			this.active = false;
		}

		int screenW = MINECRAFT.getWindow().getGuiScaledWidth();
		int screenH = MINECRAFT.getWindow().getGuiScaledHeight();

		// Sync position avec le HUD (le slide continue pendant que le chat est ouvert)
		this.setX(ScreenshotPreview.getX(screenW));
		this.setY(ScreenshotPreview.getY(screenH));

		// Pause/resume selon hover
		if (isHovered() && active) {
			ScreenshotPreview.pause();
			ScreenshotPreview.setHovered(true);
		} else {
			ScreenshotPreview.resume();
			ScreenshotPreview.setHovered(false);
		}

		// Délègue le rendu au HUD
		ScreenshotPreview.render(graphics);

		float hoverProgress = ScreenshotPreview.getHoverProgress();
		if (hoverProgress > 0f) {
			updateButtonHovers(mouseX, mouseY);
			renderButtons(graphics, hoverProgress);
		} else {
			// Reset quand l'overlay disparait
			copyHover.reset();
			deleteHover.reset();
		}
	}

	private void updateButtonHovers(int mouseX, int mouseY) {
		int halfW = this.width / 2;
		int previewH = this.height - ScreenshotPreview.BAR_HEIGHT - 2;

		boolean hoverCopy = mouseX >= this.getX() && mouseX < this.getX() + halfW
				&& mouseY >= this.getY() && mouseY < this.getY() + previewH;
		boolean hoverDelete = mouseX >= this.getX() + halfW && mouseX < this.getX() + this.width
				&& mouseY >= this.getY() && mouseY < this.getY() + previewH;

		copyHover.update(hoverCopy);
		deleteHover.update(hoverDelete);
	}

	private void renderButtons(GuiGraphicsExtractor graphics, float hoverProgress) {
		int halfW = width / 2;

		// Fond semi-transparent fadein
		int overlayAlpha = (int) (0x88 * hoverProgress);
		graphics.fill(getX(), getY(), getX() + width, getY() + height, (overlayAlpha << 24));

		// Bouton Copier
		if (copyHover.progress() > 0) {
			int copyAlpha = (int) (0x44 * copyHover.progress() * hoverProgress);
			graphics.fill(getX(), getY(), getX() + halfW, getY() + height, ARGB.color(copyAlpha, Colors.WHITE));
		}
		renderIcon(graphics, COPY_SPRITE, getX(), getY(), halfW, height, hoverProgress);
		renderLabel(graphics, getX(), getY(), halfW, height, Component.translatable("screenshot_overhaul.copy"), hoverProgress);

		// Bouton Supprimer
		int deleteX = getX() + halfW;
		if (deleteHover.progress() > 0) {
			int deleteAlpha = (int) (0x44 * deleteHover.progress() * hoverProgress);
			graphics.fill(deleteX, getY(), deleteX + halfW, getY() + height, ARGB.color(deleteAlpha, Colors.RED));
		}
		renderIcon(graphics, DELETE_SPRITE, deleteX, getY(), halfW, height, hoverProgress);
		renderLabel(graphics, deleteX, getY(), halfW, height, Component.translatable("screenshot_overhaul.delete"), hoverProgress);

		if (copyHover.progress() > 0 || deleteHover.progress() > 0) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
		}
	}

	private void renderIcon(GuiGraphicsExtractor graphics, Identifier icon, int x, int y, int areaW, int areaH, float alpha) {
		int iconSize = Math.min(areaW, areaH) / 3;
		int iconX = x + (areaW - iconSize) / 2;
		int iconY = y + (areaH - iconSize) / 3;
		graphics.blitSprite(GuiPipeline.TEXTURED, icon, iconX, iconY, iconSize, iconSize, ARGB.color(alpha, Colors.WHITE));
	}

	private void renderLabel(GuiGraphicsExtractor graphics, int x, int y, int areaW, int areaH, Component text, float alpha) {
		int iconSize = Math.min(areaW, areaH) / 3;
		graphics.centeredText(MINECRAFT.font, text, x + areaW / 2, y + (areaH + iconSize) / 2, ARGB.color(alpha, Colors.WHITE));
	}

	@Override
	public void onClick(MouseButtonEvent click, boolean doubleClick) {
		int halfW = this.width / 2;
		int previewH = this.height - ScreenshotPreview.BAR_HEIGHT - 2;

		if (click.y() < this.getY() || click.y() >= this.getY() + previewH) return;

		if (click.x() >= this.getX() && click.x() < this.getX() + halfW) {
			ScreenshotPreview.copyCurrentScreenshot();
		} else if (click.x() >= this.getX() + halfW && click.x() < this.getX() + this.width) {
			ScreenshotPreview.deleteCurrentScreenshot();
		}
		ScreenshotPreview.dismiss();
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
