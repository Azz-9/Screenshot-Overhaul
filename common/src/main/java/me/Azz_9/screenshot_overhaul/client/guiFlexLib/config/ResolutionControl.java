package me.Azz_9.screenshot_overhaul.client.guiFlexLib.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import me.Azz_9.flex_lib.client.config.gui.AbstractOptionControl;
import me.Azz_9.flex_lib.client.config.gui.Clicks;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.events.focus.BlurEvent;
import me.Azz_9.flex_lib.client.gui.events.input.InputEvent;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib.Resolution2D;

/**
 * The control of a {@link ResolutionOption}: a button for each preset, then the width and the height in two fields.
 *
 * <p>A field that is not a number yet (empty) leaves the option as it is; the field shows the number of the option
 * again when it loses the focus. A side outside of the accepted range turns its field red.</p>
 */
public final class ResolutionControl extends AbstractOptionControl<Resolution2D> {

	private static final int DIMENSION_WIDTH = 50;
	/** 16 384 is 5 digits; more would not be accepted anyway. */
	private static final int DIMENSION_MAX_LENGTH = 5;

	private final @NotNull ResolutionOption option;
	private final @NotNull TextInput widthInput;
	private final @NotNull TextInput heightInput;

	public ResolutionControl(final @NotNull ResolutionOption option) {
		super(new ControlRow());
		this.option = option;
		ControlRow row = (ControlRow) element();

		for (ResolutionOption.Preset preset : option.presets()) {
			FlexButton button = new FlexButton();
			button.addTextLiteral(preset.label());
			// the presets share what the two fields leave
			button.declaredStyle()
					.set(StyleProperties.FLEX_GROW, 1f)
					.set(StyleProperties.FLEX_BASIS, Length.zero())
					.set(StyleProperties.MIN_WIDTH, Length.zero());
			Clicks.onClick(button, () -> choose(preset.resolution()));
			row.addPart(button);
		}

		widthInput = dimensionInput("screenshot_overhaul.width");
		Div times = new Div();
		times.addTextLiteral("×");
		heightInput = dimensionInput("screenshot_overhaul.height");
		row.addPart(widthInput);
		row.add(times);
		row.addPart(heightInput);

		bindDimension(widthInput, Resolution2D::width, width -> new Resolution2D(width, option.getWorkingValue().height()));
		bindDimension(heightInput, Resolution2D::height, height -> new Resolution2D(option.getWorkingValue().width(), height));

		// only the side that is out of range is red, not both fields
		row.onInvalidChanged(invalid -> {
			Resolution2D current = option.getWorkingValue();
			widthInput.setInvalid(invalid && !ResolutionOption.isInRange(current.width()));
			heightInput.setInvalid(invalid && !ResolutionOption.isInRange(current.height()));
		});

		showValue(option.getWorkingValue());
	}

	private static @NotNull TextInput dimensionInput(final @NotNull String labelKey) {
		TextInput input = new TextInput();
		input.narrationLabel(labelKey);
		input.setMaxLength(DIMENSION_MAX_LENGTH);
		input.setValidator(text -> text.matches("\\d*"));
		input.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(DIMENSION_WIDTH))
				.set(StyleProperties.FLEX_SHRINK, 0f);
		return input;
	}

	/** Makes {@code input} edit one side of the resolution. */
	private void bindDimension(
			final @NotNull TextInput input,
			final @NotNull ToIntFunction<Resolution2D> side,
			final @NotNull IntFunction<Resolution2D> withSide
	) {
		input.events().addEventListener(InputEvent.class, _ -> {
			Integer number = parse(input.getValue());
			// empty: the option keeps its last number until the field holds one
			if (number != null) userInput(withSide.apply(number));
		});
		input.events().addEventListener(BlurEvent.class, _ -> input.setValue(Integer.toString(side.applyAsInt(option.getWorkingValue()))));
	}

	private static @Nullable Integer parse(final @NotNull String text) {
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@Override
	public void showValue(final @NotNull Resolution2D resolution) {
		widthInput.setValue(Integer.toString(resolution.width()));
		heightInput.setValue(Integer.toString(resolution.height()));
	}
}
