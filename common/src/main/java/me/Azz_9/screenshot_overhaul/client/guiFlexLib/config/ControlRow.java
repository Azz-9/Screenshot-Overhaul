package me.Azz_9.screenshot_overhaul.client.guiFlexLib.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexElement;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.AlignItems;
import me.Azz_9.flex_lib.client.gui.style.properties.Display;

/**
 * The element of a control made of several parts (a field and a button, two fields and presets, ...).
 *
 * <p>{@code OptionBinder} only disables and invalidates the element of the control. A pseudo state is not inherited by
 * the children, so this row passes it on to its parts, otherwise they would be drawn as if they were enabled.</p>
 */
final class ControlRow extends Div {

	private static final int GAP = 4;

	private final @NotNull List<FlexElement> parts = new ArrayList<>();
	private @Nullable Consumer<Boolean> invalidHandler;

	ControlRow() {
		declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.GAP, Length.px(GAP));
	}

	<T extends FlexElement> @NotNull T addPart(final @NotNull T part) {
		parts.add(part);
		return add(part);
	}

	/** Replaces the default behavior (every part is marked invalid) when only some of the parts are at fault. */
	void onInvalidChanged(final @NotNull Consumer<Boolean> handler) {
		this.invalidHandler = handler;
	}

	@Override
	public void setDisabled(final boolean disabled) {
		super.setDisabled(disabled);
		for (FlexElement part : parts) {
			part.setDisabled(disabled);
		}
	}

	@Override
	public void setInvalid(final boolean invalid) {
		super.setInvalid(invalid);
		if (invalidHandler != null) {
			invalidHandler.accept(invalid);
			return;
		}
		for (FlexElement part : parts) {
			part.setInvalid(invalid);
		}
	}
}
