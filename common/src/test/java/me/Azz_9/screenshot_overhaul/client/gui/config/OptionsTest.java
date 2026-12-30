package me.Azz_9.screenshot_overhaul.client.gui.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.config.Config.Resolution2D;
import me.Azz_9.screenshot_overhaul.testing.GuiTestSupport;
import me.azz_9.flex_lib.client.component.FlexElement;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.flex_lib.client.config.ConfigOption;
import me.azz_9.flex_lib.client.config.gui.ConfigScreen;
import me.azz_9.flex_lib.client.config.gui.OptionBinder;

/** The options the mod adds to those of Flex Lib, and the config screen that uses them. */
class OptionsTest extends GuiTestSupport {

	// ---------------------------------------------------------------- resolution

	private final ResolutionOption resolution = ResolutionOption.builder(Config.screenshotResolution)
			.addPreset(Resolution2D.fullHD(), "Full HD")
			.addPreset(Resolution2D.UHD(), "UHD")
			.build();

	private FlexElement showResolution() {
		ResolutionControl control = new ResolutionControl(resolution);
		OptionBinder.bind(resolution, control);
		return show(control.element());
	}

	@Test
	void aPresetFillsTheFields() {
		FlexElement control = showResolution();
		List<TextInput> fields = findAll(control, TextInput.class);
		assertEquals("2560", fields.get(0).value());
		assertEquals("1440", fields.get(1).value());

		press(findAll(control, FlexButton.class).get(1));

		assertEquals(Resolution2D.UHD(), resolution.workingValue());
		assertEquals("3840", fields.get(0).value());
		assertEquals("2160", fields.get(1).value());
		assertEquals(Resolution2D.QHD(), Config.screenshotResolution.value(), "not before it is saved");
	}

	@Test
	void eachFieldChangesItsSide() {
		List<TextInput> fields = findAll(showResolution(), TextInput.class);

		type(fields.get(0), "800");
		type(fields.get(1), "600");
		assertEquals(new Resolution2D(800, 600), resolution.workingValue());

		type(fields.get(0), "");
		type(fields.get(0), "-1");
		type(fields.get(0), "x");
		assertEquals(new Resolution2D(800, 600), resolution.workingValue(), "only a number changes it");
	}

	@Test
	void onlyTheSideOutOfRangeIsInvalid() {
		List<TextInput> fields = findAll(showResolution(), TextInput.class);

		type(fields.get(1), "0");
		assertFalse(resolution.isValid());
		assertFalse(fields.get(0).isInvalid());
		assertTrue(fields.get(1).isInvalid());

		type(fields.get(1), Integer.toString(Config.MAX_WINDOW_SIZE));
		assertTrue(resolution.isValid());
		assertFalse(fields.get(1).isInvalid());

		type(fields.get(1), Integer.toString(Config.MAX_WINDOW_SIZE + 1));
		assertFalse(resolution.isValid());
	}

	// ---------------------------------------------------------------- path

	@Test
	void aPathIsShownAsItIsStored() {
		Path stored = Config.screenshotsDir.value();
		PathOption option = PathOption.builder(Config.screenshotsDir).build();
		TextInput field = findAll(show(new PathControl(option).element()), TextInput.class).getFirst();

		assertEquals(stored.toString(), field.value());
		assertEquals(screenshotsDir.toString(), field.tooltip().getString());
		assertTrue(field.isReadOnly());
	}

	@Test
	void theFilterIsDescribedByItsExtensionByDefault() {
		assertNull(PathOption.builder(Config.screenshotsDir).build().fileExtensionDescription());
		assertEquals("Images", PathOption.builder(Config.screenshotsDir).filterExtension("png", "Images").build().fileExtensionDescription());
	}

	// ---------------------------------------------------------------- screen

	@SuppressWarnings("unchecked")
	private static <T extends ConfigOption<?>> T option(final ConfigScreen screen, final Object entry) {
		return (T) screen.session().options().stream().filter(option -> option.entry() == entry).findFirst().orElseThrow();
	}

	@Test
	void theDefaultRecycleBinFollowsTheDirectoryBeingChosen() {
		ConfigScreen screen = (ConfigScreen) Config.screen(null);
		PathOption screenshots = option(screen, Config.screenshotsDir);
		PathOption recycleBin = option(screen, Config.recycleBinDir);
		assertEquals(screenshotsDir.resolveSibling("shots_recycle_bin"), recycleBin.resolve(recycleBin.workingValue()));

		screenshots.setWorkingValue(screenshotsDir.resolveSibling("other"));
		assertEquals(screenshotsDir.resolveSibling("other_recycle_bin"), recycleBin.resolve(recycleBin.workingValue()));

		recycleBin.setWorkingValue(screenshotsDir.resolveSibling("other"));
		assertFalse(recycleBin.isValid(), "it would hide every screenshot");
	}

	@Test
	void anOptionIsEnabledWithTheOneItDependsOn() {
		ConfigScreen screen = (ConfigScreen) Config.screen(null);
		ConfigOption<Boolean> hideHud = option(screen, Config.hideHudOnScreenshot);
		ConfigOption<Boolean> hideChat = option(screen, Config.hideChatOnScreenshot);
		ConfigOption<Boolean> onAdvancement = option(screen, Config.grabScreenshotOnAdvancement);
		ConfigOption<Boolean> useName = option(screen, Config.useAdvancementFileName);
		ConfigOption<String> name = option(screen, Config.advancementFileName);
		assertTrue(hideChat.isEnabled());
		assertFalse(name.isEnabled());

		hideHud.setWorkingValue(true);
		useName.setWorkingValue(true);
		assertFalse(hideChat.isEnabled(), "the HUD holds the chat");
		assertFalse(name.isEnabled());

		onAdvancement.setWorkingValue(true);
		assertTrue(name.isEnabled());
	}
}
