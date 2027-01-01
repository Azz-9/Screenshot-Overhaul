package me.azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import com.mojang.blaze3d.platform.cursor.CursorTypes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.jspecify.annotations.Nullable;

import me.azz_9.flex_lib.client.graphics.Loading;
import me.azz_9.screenshot_overhaul.client.Colors;
import me.azz_9.screenshot_overhaul.client.ScreenshotDrawHelper;
import me.azz_9.screenshot_overhaul.client.cache.ScreenshotTextureCache;
import me.azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.azz_9.screenshot_overhaul.client.texture.ScreenshotTexture;

/**
 * Full view of a screenshot opened from Xaero's World Map.
 * Each loader plugs it into the map screen in its own way.
 */
public class ScreenshotViewer {

	private static final int SCREENSHOT_PADDING = 40;
	private static final int DONE_BUTTON_WIDTH = 200;
	private static final int DONE_BUTTON_HEIGHT = 20;
	private static final int DONE_BUTTON_BOTTOM_MARGIN = (SCREENSHOT_PADDING - DONE_BUTTON_HEIGHT) / 2;

	private @Nullable Screenshot selectedScreenshot = null;
	private @Nullable Button doneButton;

	public void init(int width, int height) {
		doneButton = Button.builder(Component.translatable("gui.done"), _ -> selectedScreenshot = null)
				.bounds((width - DONE_BUTTON_WIDTH) / 2,
						height - DONE_BUTTON_BOTTOM_MARGIN - DONE_BUTTON_HEIGHT,
						DONE_BUTTON_WIDTH, DONE_BUTTON_HEIGHT)
				.build();
	}

	public boolean isOpen() {
		return selectedScreenshot != null;
	}

	/**
	 * Opens the screenshot if the map element which was clicked is one.
	 */
	public void onElementClicked(@Nullable Object element) {
		if (element instanceof Screenshot screenshot) selectedScreenshot = screenshot;
	}

	/**
	 * To call after the map has been extracted, with the real mouse position.
	 */
	public void extractRenderState(GuiGraphicsExtractor guiGraphics, @Nullable Object hoveredElement,
	                               int mouseX, int mouseY, float partialTicks) {
		if (selectedScreenshot == null) {
			// hover cursor
			if (hoveredElement instanceof Screenshot)
				guiGraphics.requestCursor(CursorTypes.POINTING_HAND);
			return;
		}

		guiGraphics.requestCursor(CursorTypes.ARROW);

		// overlay
		guiGraphics.fill(0, 0, guiGraphics.guiWidth(), guiGraphics.guiHeight(), Colors.BLACK_TRANSPARENT);

		ScreenshotTexture texture = ScreenshotTextureCache.getFullView(selectedScreenshot.file().toPath());
		int boxW = guiGraphics.guiWidth() - SCREENSHOT_PADDING * 2;
		int boxH = guiGraphics.guiHeight() - SCREENSHOT_PADDING * 2;
		int centerX = guiGraphics.guiWidth() / 2;
		int centerY = guiGraphics.guiHeight() / 2;

		if (!texture.isReady()) {
			guiGraphics.fill(
					SCREENSHOT_PADDING, SCREENSHOT_PADDING,
					guiGraphics.guiWidth() - SCREENSHOT_PADDING,
					guiGraphics.guiHeight() - SCREENSHOT_PADDING,
					Colors.BLACK_TRANSPARENT
			);
			Loading.renderSpinningSquares(
					guiGraphics,
					centerX, centerY,
					boxH / 20, boxH / 10,
					1f);
		} else {
			ScreenshotDrawHelper.drawContainCenter(
					guiGraphics,
					texture,
					centerX, centerY,
					boxW, boxH,
					Colors.WHITE
			);
		}

		if (doneButton != null) doneButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
	}

	/**
	 * To call only when {@link #isOpen()}: the done button is then the only thing which can be clicked.
	 */
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return doneButton != null && doneButton.mouseClicked(event, doubleClick);
	}

	/**
	 * To call only when {@link #isOpen()}.
	 */
	public void keyPressed(KeyEvent event) {
		if (event.isEscape()) selectedScreenshot = null;
	}
}
