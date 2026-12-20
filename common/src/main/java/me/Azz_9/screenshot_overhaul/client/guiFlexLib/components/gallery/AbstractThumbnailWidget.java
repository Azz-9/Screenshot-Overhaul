package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexClickableDiv;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;

public abstract class AbstractThumbnailWidget extends FlexClickableDiv {

	private @Nullable Div topLeftButton;
	private @Nullable Div topRightButton;

	public abstract void load();

	public abstract void showRightClickMenu(double mouseX, double mouseY);

	public void setTopLeftButton(@NotNull EntryToggleButton topLeftButton) {
		setTopButton(topLeftButton, true);
	}

	public void setTopRightButton(@NotNull EntryToggleButton topRightButton) {
		setTopButton(topRightButton, false);
	}

	public void setTopButton(@NotNull EntryToggleButton topButton, boolean left) {
		Div button;
		if (left) button = topLeftButton;
		else button = topRightButton;

		if (button != null) remove(button);

		add(topButton);

		if (left) {
			topButton.declaredStyle().set(StyleProperties.LEFT, Length.zero());
			topLeftButton = topButton;
		} else {
			topButton.declaredStyle().set(StyleProperties.RIGHT, Length.zero());
			topRightButton = topButton;
		}
	}
}
