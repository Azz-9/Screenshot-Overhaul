package me.azz_9.screenshot_overhaul.client.gui.components.gallery;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import me.azz_9.screenshot_overhaul.testing.GuiTestSupport;

class EntryToggleButtonTest extends GuiTestSupport {

	private final List<Boolean> presses = new ArrayList<>();

	@Test
	void aPressTogglesTheButton() {
		EntryToggleButton button = show(EntryToggleButton.createFavorite(8, presses::add, true));
		assertTrue(button.isToggled());

		press(button);
		press(button);

		assertEquals(List.of(false, true), presses);
		assertTrue(button.isToggled());
	}

	@Test
	void theTooltipSaysTheState() {
		EntryToggleButton button = EntryToggleButton.createHideFromMap(8, presses::add, false);
		assertEquals("screenshot_overhaul.hide_from_worldmap", button.tooltip().getString());

		button.setToggled(true);
		assertEquals("screenshot_overhaul.hidden_from_worldmap", button.tooltip().getString());
		assertEquals(List.of(), presses, "only a press is told");
	}
}
