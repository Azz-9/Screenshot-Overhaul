package me.Azz_9.screenshot_overhaul.client.gui.components.dialog;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.config.gui.UnsavedChangesDialog;
import me.azz_9.flex_lib.client.event.mouse.MouseDownEvent;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.*;

/**
 * A popup that asks before doing something that cannot be undone, with the look of the {@link UnsavedChangesDialog} of
 * Flex Lib. Add it to the root of the screen, and remove it in both callbacks. Escape never reaches the elements: the
 * screen handles it.
 */
public class ConfirmDialog extends Div {

	private static final int POPUP_MIN_WIDTH = 280;
	private static final int POPUP_MIN_HEIGHT = 100;
	private static final int BUTTON_WIDTH = 120;
	private static final int BUTTON_GAP = 8;

	/**
	 * @param onCancel called when the user dismisses the popup, by its button or by a press outside of it
	 */
	public ConfirmDialog(
			final @NotNull Component title,
			final @NotNull Component body,
			final @NotNull String confirmKey,
			final @NotNull Runnable onConfirm,
			final @NotNull Runnable onCancel
	) {
		declaredStyle()
				.set(StyleProperties.POSITION, Position.FIXED)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.LEFT, Length.zero())
				.set(StyleProperties.Z_INDEX, 1000)
				.set(StyleProperties.BACKGROUND_COLOR, UnsavedChangesDialog.BACKDROP_COLOR)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER);
		events().addEventListener(MouseDownEvent.class, event -> {
			// the presses inside the popup bubble up to here
			if (event.target() == this && event.leftClick()) onCancel.run();
		});

		Div titleRow = new Div();
		titleRow.addTextLiteral(title.getString());
		titleRow.declaredStyle()
				.set(StyleProperties.TEXT_ALIGN, TextAlign.CENTER);

		Div bodyRow = new Div();
		bodyRow.addTextLiteral(body.getString());
		bodyRow.declaredStyle()
				.set(StyleProperties.MINECRAFT_COLOR, UnsavedChangesDialog.BODY_COLOR)
				.set(StyleProperties.WHITE_SPACE, WhiteSpace.WRAP)
				.set(StyleProperties.FLEX_GROW, 1f);

		Div buttons = new Div();
		buttons.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.GAP, Length.px(BUTTON_GAP));
		buttons.addAll(createButton("gui.cancel", onCancel), createButton(confirmKey, onConfirm));

		Div popup = new Div();
		popup.declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(40))
				.set(StyleProperties.MIN_WIDTH, Length.px(POPUP_MIN_WIDTH))
				.set(StyleProperties.MIN_HEIGHT, Length.px(POPUP_MIN_HEIGHT))
				.set(StyleProperties.BACKGROUND_COLOR, UnsavedChangesDialog.POPUP_COLOR)
				.set(StyleProperties.BORDER, Sides.of(Border.of(Length.px(1), LineStyle.SOLID, UnsavedChangesDialog.BORDER_COLOR)))
				.set(StyleProperties.PADDING, Sides.of(Length.px(11), Length.px(15)))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.GAP, Length.px(5));
		popup.addAll(titleRow, bodyRow, buttons);
		add(popup);
	}

	private static @NotNull FlexButton createButton(final @NotNull String translationKey, final @NotNull Runnable action) {
		FlexButton button = new FlexButton();
		button.addText(translationKey);
		Clicks.onPress(button, action);
		button.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(BUTTON_WIDTH));
		return button;
	}
}
