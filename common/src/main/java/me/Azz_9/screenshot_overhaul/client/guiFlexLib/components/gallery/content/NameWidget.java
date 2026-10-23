package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.content;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import org.jetbrains.annotations.NotNull;

import me.Azz_9.flex_lib.client.gui.FlexColors;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.layout.Box;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.Border;
import me.Azz_9.flex_lib.client.gui.style.properties.TextAlign;
import me.Azz_9.screenshot_overhaul.client.Colors;

public class NameWidget extends TextInput {
	/** Duration of the underline animation, in milliseconds. */
	private static final long UNDERLINE_DURATION_MS = 200L;

	/** Progress of the underline when the current animation started (0 = hidden, 1 = under the whole text). */
	private float underlineFrom = 0.0f;
	private float underlineTarget = 0.0f;
	private long underlineStartTime = 0L;

	public NameWidget(final @NotNull Dimension height, final @NotNull String initialText) {
		setMaxLength(255);
		setValue(initialText);

		declaredStyle()
				.set(StyleProperties.HEIGHT, height)
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.BORDER, Sides.of(Border.byDefault()))
				.set(StyleProperties.TEXT_ALIGN, TextAlign.CENTER);
	}

	@Override
	public void render(final @NotNull GuiGraphicsExtractor graphics, final float opacity) {
		super.render(graphics, opacity);

		float progress = underlineProgress();
		if (progress > 0.001f) {
			renderUnderline(graphics, opacity, progress);
		}
	}

	private float underlineProgress() {
		long now = Util.getMillis();
		float target = isFocused() ? 1.0f : 0.0f;
		if (target != underlineTarget) {
			// restart from where the underline is now, so that reversing mid-animation does not jump
			underlineFrom = progressAt(now);
			underlineTarget = target;
			underlineStartTime = now;
		}
		return progressAt(now);
	}

	private float progressAt(final long time) {
		float t = Mth.clamp((time - underlineStartTime) / (float) UNDERLINE_DURATION_MS, 0.0f, 1.0f);
		float eased = 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t); // ease-out cubic
		return Mth.lerp(eased, underlineFrom, underlineTarget);
	}

	private void renderUnderline(final @NotNull GuiGraphicsExtractor graphics, final float opacity, final float progress) {
		Box content = contentBox();
		int contentLeft = content.roundedLeft();
		int contentRight = content.roundedRight();

		int left = Math.max(getScreenX(0), contentLeft);
		int right = Math.min(getScreenX(getValue().length()), contentRight);

		// the underline grows from the cursor to both ends of the text
		int cursorX = Mth.clamp(getScreenX(getCursorPosition()), left, right);
		int animLeft = Mth.lerpDiscrete(progress, cursorX, left);
		int animRight = Mth.lerpDiscrete(progress, cursorX, right);

		int y = textY() + MINECRAFT.font.lineHeight + 1;
		graphics.fill(animLeft, y, animRight, y + 1, FlexColors.alphaFloat(opacity, Colors.WHITE));
	}
}
