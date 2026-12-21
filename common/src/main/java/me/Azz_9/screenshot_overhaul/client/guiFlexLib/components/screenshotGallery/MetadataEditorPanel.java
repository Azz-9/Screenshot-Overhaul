package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery;

import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.*;

import me.Azz_9.flex_lib.client.gui.FlexColors;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.button.FlexIconButton;
import me.Azz_9.flex_lib.client.gui.components.inputs.TextInput;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseDownEvent;
import me.Azz_9.flex_lib.client.gui.events.input.InputEvent;
import me.Azz_9.flex_lib.client.gui.renderer.Ease;
import me.Azz_9.flex_lib.client.gui.style.*;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

/**
 * Panel sliding in from the right edge of the full view, listing the editable fields of a screenshot's
 * {@link Metadata}. Each edit is written to the metadata at once, like the rest of the gallery; the entry of the
 * screenshot tracks the changes and saves or reverts them with the screen.
 * <p>
 * The panel stays in the tree: it is only moved off screen when closed, so that the slide is a plain transition of
 * its {@code transform}.
 */
public class MetadataEditorPanel extends Div {

	private static final int PANEL_PADDING = 10;
	private static final int FIELD_HEIGHT = 20;
	private static final int LABEL_HEIGHT = 10;
	private static final int FIELD_GAP = 6;
	private static final int BUTTON_SIZE = 20;
	private static final int SLIDE_DURATION_MS = 400;
	private static final int MAX_STRING_LENGTH = 200;

	private static final @NotNull DateTimeFormatter TIMESTAMP_TOOLTIP_FORMATTER = DateTimeFormatter
			.ofPattern("dd/MM/yyyy HH:mm:ss")
			.withZone(ZoneId.systemDefault());

	private final @NotNull Div fieldList;
	private final @Nullable Runnable onMetadataChanged;

	private boolean open = false;

	/**
	 * @param width             width of the panel, in pixels
	 * @param onMetadataChanged called each time a field writes a new value to the metadata
	 * @param onClosed          called when the panel is closed by its own close button
	 */
	public MetadataEditorPanel(
			final int width,
			final @Nullable Runnable onMetadataChanged,
			final @NotNull Runnable onClosed
	) {
		this.onMetadataChanged = onMetadataChanged;

		declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.WIDTH, Length.px(width))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_SEMI_TRANSPARENT)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.TRANSFORM, Transform.builder().translateX(Length.percent(100)).build())
				.transition(new Transition<>(StyleProperties.TRANSFORM, SLIDE_DURATION_MS, Ease.EASE_OUT));

		Div header = new Div();
		header.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.PADDING, Sides.of(Length.px(PANEL_PADDING)));

		Div title = new Div();
		title.addText("screenshot_overhaul.edit_metadata");
		title.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f);

		FlexIconButton closeButton = FlexIconButton.basic20x20(CommonSprites.CLOSE_SPRITE);
		closeButton.tooltip("screenshot_overhaul.close");
		closeButton.events().addEventListener(MouseDownEvent.class, _ -> {
			setOpen(false);
			onClosed.run();
		});
		closeButton.declaredStyle()
				.set(StyleProperties.FLEX_SHRINK, 0f);

		header.addAll(title, closeButton);

		fieldList = new Div();
		fieldList.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.MIN_HEIGHT, Length.zero())
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.GAP, Length.px(FIELD_GAP))
				.set(StyleProperties.OVERFLOW_Y, Overflow.AUTO)
				.set(StyleProperties.SCROLL_BEHAVIOR, ScrollBehavior.SMOOTH)
				.set(StyleProperties.PADDING, Sides.of(Length.zero(), Length.zero(), Length.px(PANEL_PADDING), Length.px(PANEL_PADDING)))
				.set(StyleProperties.SCROLLBAR_INSET, new ScrollbarInset(ScrollbarWidth.THIN, PANEL_PADDING));

		addAll(header, fieldList);
	}

	public boolean isOpen() {
		return open;
	}

	/** Slides the panel in or out. */
	public void setOpen(final boolean open) {
		this.open = open;
		declaredStyle().set(
				StyleProperties.TRANSFORM,
				open ? Transform.builder().translateX(Length.zero()).build()
						: Transform.builder().translateX(Length.percent(100)).build()
		);
	}

	/** Rebuilds the fields for {@code screenshot}. */
	public void init(final @NotNull Screenshot screenshot) {
		fieldList.removeAll();

		Metadata meta = screenshot.getMetadata();

		intField(meta::getX, meta::setX, "screenshot_overhaul.metadata.x");
		intField(meta::getY, meta::setY, "screenshot_overhaul.metadata.y");
		intField(meta::getZ, meta::setZ, "screenshot_overhaul.metadata.z");
		stringField(
				() -> meta.getDimension() == null ? null : meta.getDimension().toString(),
				v -> meta.setDimension(v == null ? null : Identifier.tryParse(v)),
				"screenshot_overhaul.metadata.dimension", null);
		stringField(
				() -> meta.getBiome() == null ? null : meta.getBiome().toString(),
				v -> meta.setBiome(v == null ? null : Identifier.tryParse(v)),
				"screenshot_overhaul.metadata.biome", null);
		numberField(
				meta.getSeed(), meta::setSeed, "screenshot_overhaul.metadata.seed",
				Long::parseLong, _ -> true, v -> v == Long.MAX_VALUE ? v : v + 1, v -> v - 1, null);
		stringField(meta::getWorldName, meta::setWorldName, "screenshot_overhaul.metadata.world_name", null);
		stringField(meta::getServerIp, meta::setServerIp, "screenshot_overhaul.metadata.server", null);
		stringField(meta::getWorldId, meta::setWorldId, "screenshot_overhaul.metadata.world_id", null);
		stringField(meta::getVersion, meta::setVersion, "screenshot_overhaul.metadata.version", null);
		stringField(
				() -> String.join(", ", meta.getResourcePacks()),
				v -> meta.setResourcePacks(v == null
						? new ArrayList<>()
						: Arrays.stream(v.split(",")).map(String::trim).toList()),
				"screenshot_overhaul.metadata.resource_packs",
				"screenshot_overhaul.metadata.resource_packs.placeholder");
		stringField(meta::getShader, meta::setShader, "screenshot_overhaul.metadata.shader", null);
		numberField(
				meta.getTimestamp(), meta::setTimestamp, "screenshot_overhaul.metadata.timestamp",
				Long::parseLong, v -> v >= 0, v -> v == Long.MAX_VALUE ? v : v + 1, v -> v - 1,
				timestamp -> TIMESTAMP_TOOLTIP_FORMATTER.format(Instant.ofEpochMilli(timestamp)));
	}

	// field builders

	private void intField(
			final @NotNull Supplier<@Nullable Integer> getter,
			final @NotNull Consumer<@Nullable Integer> setter,
			final @NotNull String labelKey
	) {
		numberField(
				getter.get(), setter, labelKey,
				Integer::parseInt, _ -> true, v -> v == Integer.MAX_VALUE ? v : v + 1, v -> v - 1, null);
	}

	private <N extends Number> void numberField(
			final @Nullable N initialValue,
			final @NotNull Consumer<@Nullable N> setter,
			final @NotNull String labelKey,
			final @NotNull Function<String, N> parser,
			final @NotNull Predicate<N> validator,
			final @NotNull UnaryOperator<N> increment,
			final @NotNull UnaryOperator<N> decrement,
			final @Nullable Function<N, String> tooltip
	) {
		fieldList.add(new NumberField<>(
				labelKey, initialValue, parser, validator, increment, decrement,
				value -> {
					setter.accept(value);
					notifyChanged();
				},
				tooltip));
	}

	private void stringField(
			final @NotNull Supplier<@Nullable String> getter,
			final @NotNull Consumer<@Nullable String> setter,
			final @NotNull String labelKey,
			final @Nullable String hintKey
	) {
		fieldList.add(new StringField(
				labelKey, getter.get(), hintKey,
				value -> {
					setter.accept(value);
					notifyChanged();
				}));
	}

	private void notifyChanged() {
		if (onMetadataChanged != null) onMetadataChanged.run();
	}

	// field widgets

	private static @NotNull Div createFieldContainer(final @NotNull String labelKey, final @NotNull Div row) {
		Div container = new Div();
		container.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.FLEX_SHRINK, 0f);

		Div label = new Div();
		label.addText(labelKey);
		label.declaredStyle()
				.set(StyleProperties.HEIGHT, Length.px(LABEL_HEIGHT));

		row.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.HEIGHT, Length.px(FIELD_HEIGHT));

		container.addAll(label, row);
		return container;
	}

	private static @NotNull TextInput createInput(final @NotNull String initialText) {
		TextInput input = new TextInput();
		input.setValue(initialText);
		input.declaredStyle()
				.set(StyleProperties.WIDTH, Dimension.auto())
				.set(StyleProperties.HEIGHT, Length.px(FIELD_HEIGHT))
				.set(StyleProperties.MIN_WIDTH, Length.zero())
				.set(StyleProperties.FLEX_BASIS, Length.zero())
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.FLEX_SHRINK, 1f);
		return input;
	}

	private static @NotNull FlexButton createSquareButton(final @NotNull String literal, final @NotNull String tooltipKey, final @NotNull Runnable onPress) {
		FlexButton button = new FlexButton();
		button.addTextLiteral(literal);
		button.tooltip(tooltipKey);
		button.events().addEventListener(MouseDownEvent.class, _ -> onPress.run());
		button.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(BUTTON_SIZE))
				.set(StyleProperties.HEIGHT, Length.px(FIELD_HEIGHT))
				.set(StyleProperties.FLEX_SHRINK, 0f);
		return button;
	}

	private static @NotNull FlexIconButton createResetButton(final @NotNull Runnable onPress) {
		FlexIconButton button = FlexIconButton.basic20x20(CommonSprites.RESET_SPRITE);
		button.tooltip("screenshot_overhaul.reset");
		button.events().addEventListener(MouseDownEvent.class, _ -> onPress.run());
		button.declaredStyle()
				.set(StyleProperties.FLEX_SHRINK, 0f);
		button.setDisabled(true);
		return button;
	}

	/**
	 * A numeric field: {@code -} and {@code +} buttons around the input and a reset button. An empty input means
	 * "no value"; an input that does not parse or is rejected by the validator is shown in red and not written.
	 */
	private static final class NumberField<N extends Number> extends Div {

		private final @Nullable N initialValue;
		private final @NotNull Function<String, N> parser;
		private final @NotNull Predicate<N> validator;
		private final @NotNull Consumer<@Nullable N> callback;
		private final @Nullable Function<N, String> tooltip;

		private final @NotNull TextInput input;
		private final @NotNull FlexIconButton resetButton;

		private @Nullable N current;

		NumberField(
				final @NotNull String labelKey,
				final @Nullable N initialValue,
				final @NotNull Function<String, N> parser,
				final @NotNull Predicate<N> validator,
				final @NotNull UnaryOperator<N> increment,
				final @NotNull UnaryOperator<N> decrement,
				final @NotNull Consumer<@Nullable N> callback,
				final @Nullable Function<N, String> tooltip
		) {
			this.initialValue = initialValue;
			this.parser = parser;
			this.validator = validator;
			this.callback = callback;
			this.tooltip = tooltip;
			this.current = initialValue;

			input = createInput(initialValue == null ? "" : initialValue.toString());
			input.setHint("screenshot_overhaul.empty");
			input.events().addEventListener(InputEvent.class, _ -> onTextChanged(input.getValue()));
			input.declaredStyle().on(PseudoState.INVALID)
					.set(StyleProperties.MINECRAFT_COLOR, FlexColors.MINECRAFT_RED);

			resetButton = createResetButton(() -> {
				input.setValue(initialValue == null ? "" : initialValue.toString());
				apply(initialValue, true);
			});

			Div row = new Div();
			row.addAll(
					createSquareButton("-", "screenshot_overhaul.int_field.decrement", () -> applyOperator(decrement)),
					input,
					createSquareButton("+", "screenshot_overhaul.int_field.increment", () -> applyOperator(increment)),
					resetButton
			);

			updateTooltip();
			add(createFieldContainer(labelKey, row));
		}

		private void onTextChanged(final @NotNull String text) {
			if (text.isEmpty()) {
				apply(null, true);
				return;
			}
			try {
				N parsed = parser.apply(text.trim());
				if (!validator.test(parsed)) {
					input.setInvalid(true);
					return;
				}
				apply(parsed, true);
				//input.setInvalid(false);
			} catch (NumberFormatException _) {
				input.setInvalid(true);
			}
		}

		private void applyOperator(final @NotNull UnaryOperator<N> operator) {
			if (current == null) return;
			N next = operator.apply(current);
			if (!validator.test(next)) return;
			input.setValue(next.toString());
			apply(next, true);
		}

		/** Takes {@code value} as the current one: shows the input as valid and writes it to the metadata. */
		private void apply(final @Nullable N value, final boolean write) {
			current = value;
			input.setInvalid(false);
			if (write) callback.accept(value);
			resetButton.setDisabled(Objects.equals(value, initialValue));
			updateTooltip();
		}

		private void updateTooltip() {
			// tooltips only take a key: a formatted date goes through as its own translation fallback
			input.tooltip(tooltip != null && current != null ? tooltip.apply(current) : null);
		}
	}

	/** A text field: the input and a reset button. An empty input means "no value". */
	private static final class StringField extends Div {

		private final @NotNull TextInput input;
		private final @NotNull FlexIconButton resetButton;

		StringField(
				final @NotNull String labelKey,
				final @Nullable String initialValue,
				final @Nullable String hintKey,
				final @NotNull Consumer<@Nullable String> setter
		) {
			input = createInput(initialValue == null ? "" : initialValue);
			input.setMaxLength(MAX_STRING_LENGTH);
			input.setHint(hintKey != null ? hintKey : "screenshot_overhaul.empty");
			input.declaredStyle().on(PseudoState.INVALID)
					.set(StyleProperties.MINECRAFT_COLOR, FlexColors.MINECRAFT_RED);

			resetButton = createResetButton(() -> {
				input.setValue(initialValue == null ? "" : initialValue);
				apply(initialValue, setter, initialValue);
			});
			input.events().addEventListener(InputEvent.class, _ -> {
				String text = input.getValue();
				apply(text.isEmpty() ? null : text.trim(), setter, initialValue);
			});

			Div row = new Div();
			row.addAll(input, resetButton);

			add(createFieldContainer(labelKey, row));
		}

		private void apply(
				final @Nullable String value,
				final @NotNull Consumer<@Nullable String> setter,
				final @Nullable String initialValue
		) {
			resetButton.setDisabled(Objects.equals(value, initialValue));
			try {
				setter.accept(value);
				input.setInvalid(false);
			} catch (Exception _) {
				input.setInvalid(true);
			}
		}
	}
}
