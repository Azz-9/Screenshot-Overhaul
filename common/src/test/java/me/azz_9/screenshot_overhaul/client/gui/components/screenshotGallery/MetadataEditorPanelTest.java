package me.azz_9.screenshot_overhaul.client.gui.components.screenshotGallery;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.component.input.TextInput;
import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.testing.GuiTestSupport;

class MetadataEditorPanelTest extends GuiTestSupport {

	/** The fields, in their order. */
	private enum Field {X, Y, Z, DIMENSION, BIOME, SEED, WORLD_NAME, SERVER, WORLD_ID, VERSION, RESOURCE_PACKS, SHADER, TIMESTAMP}

	private final Metadata metadata = Metadata.empty();
	private MetadataEditorPanel panel;
	private int changes;

	@BeforeEach
	void createPanel() {
		metadata.setX(10);
		metadata.setDimension(Identifier.withDefaultNamespace("overworld"));
		metadata.setResourcePacks(List.of("Vanilla", "Faithful"));
		metadata.setTimestamp(0L);

		panel = show(new MetadataEditorPanel(200, () -> changes++, () -> {
		}));
		panel.init(screenshot("a.png", metadata));
		panel.setOpen(true);
	}

	private TextInput input(final Field field) {
		List<TextInput> inputs = findAll(panel, TextInput.class);
		assertEquals(Field.values().length, inputs.size());
		return inputs.get(field.ordinal());
	}

	/** A button of the row of {@code field}; the last one resets it. */
	private FlexButton button(final Field field, final int index) {
		return findAll((Div) input(field).parent(), FlexButton.class).get(index);
	}

	@Test
	void theFieldsShowTheMetadata() {
		assertEquals("10", input(Field.X).value());
		assertEquals("", input(Field.Y).value());
		assertEquals("minecraft:overworld", input(Field.DIMENSION).value());
		assertEquals("Vanilla, Faithful", input(Field.RESOURCE_PACKS).value());
		assertEquals("0", input(Field.TIMESTAMP).value());
		assertEquals(0, changes);
	}

	@Test
	void whatIsTypedIsWritten() {
		type(input(Field.X), "-25");
		type(input(Field.SEED), "-9223372036854775808");
		type(input(Field.WORLD_NAME), " My world ");
		type(input(Field.BIOME), "plains");
		type(input(Field.RESOURCE_PACKS), "One ,Two");

		assertEquals(-25, metadata.getX());
		assertEquals(Long.MIN_VALUE, metadata.getSeed());
		assertEquals("My world", metadata.getWorldName());
		assertEquals(Identifier.withDefaultNamespace("plains"), metadata.getBiome());
		assertEquals(List.of("One", "Two"), metadata.getResourcePacks());
		assertEquals(5, changes);
	}

	@Test
	void aCommaInANameIsEscaped() {
		type(input(Field.RESOURCE_PACKS), "Bigger\\, Better, Vanilla");
		assertEquals(List.of("Bigger, Better", "Vanilla"), metadata.getResourcePacks());
	}

	@Test
	void anEmptyFieldHasNoValue() {
		type(input(Field.X), "");
		type(input(Field.DIMENSION), "");
		type(input(Field.RESOURCE_PACKS), "");

		assertNull(metadata.getX());
		assertNull(metadata.getDimension());
		assertEquals(List.of(), metadata.getResourcePacks());
	}

	@Test
	void aNumberThatIsNotOneIsNotWritten() {
		for (String text : List.of("12a", "99999999999", "-")) {
			type(input(Field.X), text);
			assertTrue(input(Field.X).isInvalid(), text);
		}
		type(input(Field.TIMESTAMP), "-1");
		assertTrue(input(Field.TIMESTAMP).isInvalid(), "no date before 1970");
		assertEquals(10, metadata.getX());
		assertEquals(0, metadata.getTimestamp());
		assertEquals(0, changes);

		type(input(Field.X), "3");
		assertFalse(input(Field.X).isInvalid());
		assertEquals(3, metadata.getX());
	}

	@Test
	void anIdentifierThatIsNotOneIsNotWritten() {
		type(input(Field.BIOME), "plains");
		type(input(Field.BIOME), "Plains!");
		assertTrue(input(Field.BIOME).isInvalid());
		assertEquals(Identifier.withDefaultNamespace("plains"), metadata.getBiome());

		type(input(Field.DIMENSION), "not an identifier");

		assertTrue(input(Field.DIMENSION).isInvalid());
		assertEquals(Identifier.withDefaultNamespace("overworld"), metadata.getDimension());
	}

	@Test
	void theButtonsAddAndRemoveOne() {
		press(button(Field.X, 1));
		press(button(Field.X, 1));
		assertEquals(12, metadata.getX());
		press(button(Field.X, 0));
		assertEquals(11, metadata.getX());
		assertEquals("11", input(Field.X).value());

		press(button(Field.Y, 1));
		assertNull(metadata.getY(), "there is nothing to add to");
		press(button(Field.TIMESTAMP, 0));
		assertEquals(0, metadata.getTimestamp(), "no date before 1970");

		type(input(Field.X), Integer.toString(Integer.MAX_VALUE));
		press(button(Field.X, 1));
		assertEquals(Integer.MAX_VALUE, metadata.getX());
	}

	@Test
	void aFieldCanBeReset() {
		assertTrue(button(Field.X, 2).isDisabled());
		type(input(Field.X), "3");
		type(input(Field.WORLD_NAME), "World");
		assertFalse(button(Field.X, 2).isDisabled());

		press(button(Field.X, 2));
		press(button(Field.WORLD_NAME, 0));

		assertEquals("10", input(Field.X).value());
		assertEquals(10, metadata.getX());
		assertTrue(button(Field.X, 2).isDisabled());
		assertNull(metadata.getWorldName());
	}

	@Test
	void theKeyboardDoesNotReachAClosedPanel() {
		assertTrue(panel.isOpen());
		assertFalse(panel.isDisabled());

		panel.setOpen(false);
		assertTrue(panel.isDisabled());
	}
}
