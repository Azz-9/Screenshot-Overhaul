package me.Azz_9.screenshot_overhaul.testing;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.SharedConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.util.ArrayList;
import java.util.List;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexElement;
import me.azz_9.flex_lib.client.component.FlexNode;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.flex_lib.client.screen.FlexScreen;

/** Base of the tests of the elements: they are shown in a screen and used with the keyboard. Nothing is drawn. */
public abstract class GuiTestSupport extends GameTestSupport {

	private static final class TestScreen extends FlexScreen {
		private TestScreen() {
			super(Component.empty());
		}
	}

	private FlexScreen screen;

	/** The sound of the buttons is in a registry. */
	@BeforeAll
	static void loadRegistries() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@BeforeEach
	void openScreen() {
		screen = new TestScreen();
		screen.resize(1000, 1000);
	}

	protected <T extends FlexElement> T show(final T element) {
		screen.root().add(element);
		screen.root().updateLayout();
		return element;
	}

	/** Presses {@code button}, which must be shown, with Enter. */
	protected void press(final FlexElement button) {
		screen.root().updateLayout();
		screen.requestFocus(button);
		screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
		screen.keyReleased(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
		screen.requestFocus(null);
	}

	/** Replaces the text of {@code input} as the user does; what its validator refuses is not typed. */
	protected static void type(final TextInput input, final String text) {
		input.selectAll();
		input.insertText(text);
	}

	/** All the elements of a type inside {@code parent}, in the order of the tree. */
	protected static <T extends FlexNode> List<T> findAll(final FlexNode parent, final Class<T> type) {
		List<T> found = new ArrayList<>();
		if (parent instanceof Div div) {
			for (FlexNode child : div.children()) {
				if (type.isInstance(child)) found.add(type.cast(child));
				found.addAll(findAll(child, type));
			}
		}
		return found;
	}
}
