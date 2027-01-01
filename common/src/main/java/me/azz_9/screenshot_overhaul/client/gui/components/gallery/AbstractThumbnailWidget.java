package me.azz_9.screenshot_overhaul.client.gui.components.gallery;

import org.jspecify.annotations.Nullable;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexClickableDiv;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;

public abstract class AbstractThumbnailWidget extends FlexClickableDiv {

	private @Nullable Div topLeftButton;
	private @Nullable Div topRightButton;

	public abstract void load();

	public abstract void showRightClickMenu(double mouseX, double mouseY);

	public void setTopLeftButton(EntryToggleButton topLeftButton) {
		setTopButton(topLeftButton, true);
	}

	public void setTopRightButton(EntryToggleButton topRightButton) {
		setTopButton(topRightButton, false);
	}

	public void setTopButton(EntryToggleButton topButton, boolean left) {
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
