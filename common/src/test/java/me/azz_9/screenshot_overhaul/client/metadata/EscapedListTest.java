package me.azz_9.screenshot_overhaul.client.metadata;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import java.util.List;

class EscapedListTest {

	@Test
	void theElementsAreReadAsTheyWereWritten() {
		for (List<String> elements : List.of(List.<String>of(), List.of("a"), List.of("a", "b, c", ",", "d\\"), List.of("\\,", "e"))) {
			assertEquals(elements, EscapedList.split(EscapedList.join(elements, ",")));
		}
		assertEquals("a, b\\,c", EscapedList.join(List.of("a", "b,c"), ", "));
	}

	/** Written before the commas were escaped. */
	@Test
	void anOldTextIsReadAsBefore() {
		assertEquals(List.of("Vanilla", "file/Faithful 32x.zip"), EscapedList.split("Vanilla,file/Faithful 32x.zip"));
		assertEquals(List.of("a\\b", "", "c"), EscapedList.split("a\\b,,c,,"));
	}
}
