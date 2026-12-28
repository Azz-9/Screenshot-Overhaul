package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;

import static me.Azz_9.screenshot_overhaul.Constants.MOD_ID;

import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

import it.unimi.dsi.fastutil.booleans.Boolean2ObjectFunction;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexClickableDiv;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.style.*;
import me.azz_9.flex_lib.client.style.length.*;
import me.azz_9.flex_lib.client.style.property.BackgroundImage;
import me.azz_9.flex_lib.client.style.property.Cursor;
import me.azz_9.flex_lib.client.style.property.Position;

public class EntryToggleButton extends FlexClickableDiv {

	private static final int PADDING = 2;

	private final @NotNull Identifier baseTexture;
	private final @NotNull Identifier hoveredTexture;
	private final @NotNull Identifier toggledTexture;
	private final @NotNull Identifier toggledHoveredTexture;

	private final @Nullable Function<Boolean, String> tooltipFunction;

	private boolean toggled;

	private final @NotNull Div innerImage;

	private EntryToggleButton(
			float size, boolean toggled, @Nullable Boolean2ObjectFunction<String> tooltipFunction,
			@NotNull Identifier baseTexture, @NotNull Identifier hoveredTexture,
			@NotNull Identifier toggledTexture, @NotNull Identifier toggledHoveredTexture
	) {
		this.tooltipFunction = tooltipFunction;
		this.baseTexture = baseTexture;
		this.hoveredTexture = hoveredTexture;
		this.toggledTexture = toggledTexture;
		this.toggledHoveredTexture = toggledHoveredTexture;

		declaredStyle()
				.set(StyleProperties.PADDING, Sides.of(Length.px(PADDING)))
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.Z_INDEX, 999)
				// else it inherits the one of the thumbnail
				.set(StyleProperties.CURSOR, Cursor.POINTER)
				.transition(new Transition<>(StyleProperties.OPACITY, 200));

		declaredStyle().parentOn(PseudoState.HOVER)
				.set(StyleProperties.OPACITY, 1f);

		innerImage = new Div();
		innerImage.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(size))
				.set(StyleProperties.HEIGHT, Length.px(size))
				.set(StyleProperties.POINTER_EVENTS, false);

		add(innerImage);

		this.toggled = toggled;
		updateInnerImage();
		updateTooltip();
	}

	private void updateInnerImage() {
		if (isToggled()) {
			declaredStyle()
					.set(StyleProperties.OPACITY, 1f);

			innerImage.declaredStyle()
					.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(toggledTexture));
			innerImage.declaredStyle().parentOn(PseudoState.HOVER)
					.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(toggledHoveredTexture));
		} else {
			declaredStyle()
					.set(StyleProperties.OPACITY, 0f);

			innerImage.declaredStyle()
					.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(baseTexture));
			innerImage.declaredStyle().parentOn(PseudoState.HOVER)
					.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(hoveredTexture));
		}
	}

	private void updateTooltip() {
		if (tooltipFunction != null) {
			setTooltip(tooltipFunction.apply(isToggled()));
		}
	}

	public boolean isToggled() {
		return toggled;
	}

	public void setToggled(boolean toggled) {
		if (this.toggled != toggled) {
			this.toggled = toggled;
			updateInnerImage();
			updateTooltip();
		}
	}

	public void toggle() {
		setToggled(!isToggled());
	}

	private static EntryToggleButton createButton(
			float size,
			@NotNull Consumer<Boolean> onPress,
			boolean toggled,
			@Nullable Boolean2ObjectFunction<String> tooltipFunction,
			@NotNull Identifier baseTexture,
			@NotNull Identifier hoveredTexture,
			@NotNull Identifier toggledTexture,
			@NotNull Identifier toggledHoveredTexture
	) {
		EntryToggleButton btn = new EntryToggleButton(
				size, toggled, tooltipFunction,
				baseTexture,
				hoveredTexture,
				toggledTexture,
				toggledHoveredTexture
		);

		Clicks.onPress(btn, () -> {
			btn.toggle();
			onPress.accept(btn.isToggled());
		});

		return btn;
	}

	public static EntryToggleButton createFavorite(float size, @NotNull Consumer<Boolean> onPress, boolean filled) {
		EntryToggleButton button = createButton(
				size,
				onPress,
				filled,
				null,
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/favorite"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/favorite_hovered"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/favorite_filled"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/favorite_filled_hovered")
		);
		// it has neither a text nor a tooltip to be named from
		button.setNarrationLabel("screenshot_overhaul.favorite");
		return button;
	}

	public static EntryToggleButton createHideFromMap(float size, @NotNull Consumer<Boolean> onPress, boolean initiallyCrossed) {
		return createButton(
				size,
				onPress,
				initiallyCrossed,
				crossed -> crossed
						? "screenshot_overhaul.hidden_from_worldmap"
						: "screenshot_overhaul.hide_from_worldmap",
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/hide_from_map"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/hide_from_map_hovered"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/hide_from_map_crossed"),
				Identifier.fromNamespaceAndPath(MOD_ID, "icon/hide_from_map_crossed_hovered")
		);
	}
}
