package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexClickableDiv;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.StyleProperties;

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

		// over the thumbnail: without it, the button would stay below the image, as in CSS
		topButton.declaredStyle().set(StyleProperties.TOP, Length.zero());
		if (left) {
			topButton.declaredStyle().set(StyleProperties.LEFT, Length.zero());
			topLeftButton = topButton;
		} else {
			topButton.declaredStyle().set(StyleProperties.RIGHT, Length.zero());
			topRightButton = topButton;
		}
	}
}
