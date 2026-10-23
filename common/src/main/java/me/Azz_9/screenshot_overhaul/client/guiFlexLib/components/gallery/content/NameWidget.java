package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.content;

import org.jetbrains.annotations.NotNull;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.style.Dimension;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.client.Colors;

public class NameWidget extends Div {

	public NameWidget(final @NotNull Dimension height) {
		declaredStyle()
				.set(StyleProperties.HEIGHT, height)
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.RED);
	}
}
