package me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.NotNull;

import java.util.List;

import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexClickableDiv;
import me.Azz_9.flex_lib.client.gui.components.FlexNode;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseDownEvent;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.PseudoState;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.client.Colors;

/**
 * A context menu, added to the root of the screen while open. It covers the whole screen with an invisible backdrop,
 * so that a press anywhere else closes it without reaching what is underneath.
 */
public class RightClickMenu extends Div {

	private static final int ITEM_HEIGHT = 20;
	private static final int SHADOW_OFFSET = 3;
	private static final int ICON_SIZE = 16;
	private static final int PADDING = 2;

	public record Item(@NotNull Identifier icon, @NotNull String translationKey, @NotNull Runnable action) {
	}

	private RightClickMenu(final float x, final float y, final float screenWidth, final float screenHeight, final @NotNull List<Item> items) {
		declaredStyle()
				.set(StyleProperties.POSITION, Position.FIXED)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.LEFT, Length.zero())
				.set(StyleProperties.Z_INDEX, 1000);
		events().addEventListener(MouseDownEvent.class, event -> {
			if (event.target() == this) close();
		});

		int iconPadding = (ITEM_HEIGHT - ICON_SIZE) / 2;
		int itemWidth = 0;
		for (Item item : items) {
			int textWidth = MINECRAFT.font.width(Component.translatable(item.translationKey()));
			itemWidth = Math.max(itemWidth, iconPadding * 3 + ICON_SIZE + textWidth);
		}
		int width = itemWidth + PADDING * 2;
		int height = ITEM_HEIGHT * items.size() + PADDING * 2;

		Div menu = new Div();
		menu.declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				// kept inside the screen
				.set(StyleProperties.LEFT, Length.px(Math.max(0, Math.min(x, screenWidth - width))))
				.set(StyleProperties.TOP, Length.px(Math.max(0, Math.min(y, screenHeight - height))))
				.set(StyleProperties.WIDTH, Length.px(width))
				.set(StyleProperties.PADDING, Sides.of(Length.px(PADDING)))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.DARK_GRAY)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				.set(StyleProperties.BOX_SHADOW, new BoxShadow(SHADOW_OFFSET, SHADOW_OFFSET, 0, Colors.BLACK_SEMI_TRANSPARENT));

		for (Item item : items) {
			menu.add(createItem(item, iconPadding));
		}

		add(menu);
	}

	private @NotNull Div createItem(final @NotNull Item item, final int iconPadding) {
		FlexClickableDiv button = new FlexClickableDiv();
		button.declaredStyle()
				.set(StyleProperties.HEIGHT, Length.px(ITEM_HEIGHT))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.GAP, Length.px(iconPadding))
				.set(StyleProperties.PADDING, Sides.of(Length.zero(), Length.px(iconPadding)))
				.set(StyleProperties.CURSOR, Cursor.POINTER);
		button.declaredStyle().on(PseudoState.HOVER)
				.set(StyleProperties.BACKGROUND_COLOR, Colors.GRAY);

		Div icon = new Div();
		icon.declaredStyle()
				.set(StyleProperties.WIDTH, Length.px(ICON_SIZE))
				.set(StyleProperties.HEIGHT, Length.px(ICON_SIZE))
				.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(item.icon()))
				.set(StyleProperties.POINTER_EVENTS, false);

		button.add(icon);
		button.addText(item.translationKey());
		button.events().addEventListener(MouseDownEvent.class, _ -> {
			close();
			item.action().run();
		});
		return button;
	}

	/** Opens a menu with its top left corner at ({@code x}, {@code y}), in root coordinates. */
	public static void open(final @NotNull Div root, final float x, final float y, final @NotNull List<Item> items) {
		closeIn(root);
		root.add(new RightClickMenu(x, y, root.borderBox().width(), root.borderBox().height(), items));
	}

	/**
	 * Closes the menu open in {@code root}, if any.
	 *
	 * @return whether there was one
	 */
	public static boolean closeIn(final @NotNull Div root) {
		for (FlexNode child : root.children()) {
			if (child instanceof RightClickMenu menu) {
				menu.close();
				return true;
			}
		}
		return false;
	}

	public void close() {
		Div parent = parent();
		if (parent != null) parent.remove(this);
	}
}
