package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components;

import org.jspecify.annotations.NonNull;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseClickEvent;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.client.Colors;

public class UnsavedChangesOverlay extends Div {

	private static final int DIALOG_MIN_WIDTH = 280;
	private static final int DIALOG_MIN_HEIGHT = 100;
	private static final int BUTTON_WIDTH = 120;
	private static final int BUTTON_GAP = 8;

	/**
	 * @param onCancel called when the user dismisses the overlay
	 * @param onDiscardAndQuit called when the user confirms quitting without saving
	 */
	public UnsavedChangesOverlay(
			@NonNull Runnable onCancel,
			@NonNull Runnable onDiscardAndQuit
	) {
		declaredStyle()
				.set(StyleProperties.POSITION, Position.FIXED)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.LEFT, Length.zero())
				.set(StyleProperties.Z_INDEX, 1000);

		Div overlay = new Div();
		overlay.events().addEventListener(MouseClickEvent.class, event -> {
			// the clicks inside the popup bubble up to here
			if (event.target() == overlay) onCancel.run();
		});
		overlay.declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.HEIGHT, Length.percent(100))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER);

		Div popup = new Div();
		popup.declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(40))
				.set(StyleProperties.MIN_WIDTH, Length.px(DIALOG_MIN_WIDTH))
				.set(StyleProperties.MIN_HEIGHT, Length.px(DIALOG_MIN_HEIGHT))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.DARK_GRAY)
				.set(StyleProperties.BORDER, Sides.of(Border.of(Length.px(1), LineStyle.SOLID, Colors.GRAY)))
				.set(StyleProperties.PADDING, Sides.of(Length.px(11), Length.px(15)))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.GAP, Length.px(5));

		Div title = new Div();
		title.addText("screenshot_overhaul.settings.unsaved.title");
		title.declaredStyle()
				.set(StyleProperties.TEXT_ALIGN, TextAlign.CENTER);

		Div body = new Div();
		body.addText("screenshot_overhaul.settings.unsaved.body");
		body.declaredStyle()
				.set(StyleProperties.MINECRAFT_COLOR, Colors.LIGHT_GRAY)
				.set(StyleProperties.FLEX_GROW, 1f);

		Div buttonsRow = new Div();
		buttonsRow.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.GAP, Length.px(BUTTON_GAP));

		FlexButton cancelButton = new FlexButton();
		cancelButton.addText("screenshot_overhaul.settings.unsaved.cancel");
		cancelButton.events().addEventListener(MouseClickEvent.class, _ -> onCancel.run());
		cancelButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(BUTTON_WIDTH));

		FlexButton discardButton = new FlexButton();
		discardButton.addText("screenshot_overhaul.settings.unsaved.discard");
		discardButton.events().addEventListener(MouseClickEvent.class, _ -> onDiscardAndQuit.run());
		discardButton.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(BUTTON_WIDTH));

		buttonsRow.addAll(cancelButton, discardButton);

		popup.addAll(title, body, buttonsRow);

		overlay.add(popup);
		add(overlay);

	}
}
