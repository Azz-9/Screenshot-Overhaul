package me.azz_9.screenshot_overhaul.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

class ConfigFormatMigratorTest {

	private static JsonObject json(final String json) {
		return JsonParser.parseString(json).getAsJsonObject();
	}

	private static void assertMigrated(final String expected, final String old) {
		assertEquals(json(expected), ConfigFormatMigrator.fromCamelCaseToSnakeCase(json(old)));
	}

	@Test
	void theKeysAreRenamedAndNotTheValues() {
		assertMigrated("{'show_preview': true, 'previewless': 'topLeft', 'list': ['aB']}",
				"{'showPreview': true, 'previewless': 'topLeft', 'list': ['aB']}");
	}

	@Test
	void theObjectsInsideAreMigratedToo() {
		assertMigrated("{'screenshot_resolution': {'max_width': {'in_px': 1}}}",
				"{'screenshotResolution': {'maxWidth': {'inPx': 1}}}");
	}

	@Test
	void severalCapitalsAreOneWord() {
		assertMigrated("{'selected_panorama_uuid': 1, 'uuid': 2}", "{'selectedPanoramaUUID': 1, 'UUID': 2}");
	}

	@Test
	void aNewFileDoesNotChange() {
		String migrated = "{'show_preview': true, 'screenshot_resolution': {'width': 1}}";
		assertMigrated(migrated, migrated);
	}
}
