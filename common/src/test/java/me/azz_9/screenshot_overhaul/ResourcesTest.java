package me.azz_9.screenshot_overhaul;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import me.azz_9.flex_lib.config.ConfigEntry;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.testing.FakeMinecraft;

/** What the compiler does not check: the translations and the lists of mixins. Runs from {@code common}. */
class ResourcesTest {

	private static final List<Path> PROJECTS = List.of(Path.of("src/main"), Path.of("../fabric/src/main"), Path.of("../neoforge/src/main"));
	private static final Path LANGUAGES = Path.of("src/main/resources/assets/screenshot_overhaul/lang");
	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?[sd]");
	private static final Pattern KEY = Pattern.compile("\"(screenshot_overhaul\\.[a-z0-9_.]*[a-z0-9_])\"");

	private static JsonObject json(final Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	private static List<Path> files(final Path directory, final String suffix) throws IOException {
		if (!Files.isDirectory(directory)) return List.of();
		try (Stream<Path> files = Files.walk(directory)) {
			return files.filter(file -> file.toString().endsWith(suffix)).toList();
		}
	}

	private static List<String> placeholders(final String text) {
		return PLACEHOLDER.matcher(text).results().map(MatchResult::group).sorted().toList();
	}

	// ---------------------------------------------------------------- translations

	@Test
	void theLanguagesHaveTheSameTexts() throws IOException {
		JsonObject english = json(LANGUAGES.resolve("en_us.json"));
		List<Path> languages = files(LANGUAGES, ".json");
		assertTrue(languages.size() > 1, "the languages were not found");

		for (Path file : languages) {
			JsonObject language = json(file);
			assertEquals(new TreeSet<>(english.keySet()), new TreeSet<>(language.keySet()), file.toString());
			for (String key : english.keySet()) {
				assertEquals(placeholders(english.get(key).getAsString()), placeholders(language.get(key).getAsString()), file + " " + key);
			}
		}
	}

	@Test
	void everyKeyInTheCodeIsTranslated() throws IOException {
		Set<String> used = new TreeSet<>();
		for (Path project : PROJECTS) {
			for (Path file : files(project.resolve("java"), ".java")) {
				KEY.matcher(Files.readString(file)).results().forEach(result -> used.add(result.group(1)));
			}
		}
		assertFalse(used.isEmpty(), "the sources were not found");

		used.removeAll(json(LANGUAGES.resolve("en_us.json")).keySet());
		assertEquals(Set.of(), used);
	}

	/** Their label is made from their key, so it is not in the code. */
	@Test
	void everyOptionHasALabel() throws IOException {
		FakeMinecraft.install();
		Set<String> labels = new TreeSet<>();
		for (ConfigEntry<?> entry : Config.CONFIG.allEntries()) labels.add(entry.labelKey());
		// not in the screen: what the galleries remember
		for (ConfigEntry<?> entry : List.of(Config.screenshotSortOrder, Config.panoramaSortOrder, Config.recycleBinSortOrder, Config.selectedPanoramaUUID)) {
			assertTrue(labels.remove(entry.labelKey()));
		}

		labels.removeAll(json(LANGUAGES.resolve("en_us.json")).keySet());
		assertEquals(Set.of(), labels);
	}

	// ---------------------------------------------------------------- mixins

	/** A mixin that is not in the list of its config is never applied, and nothing says it. */
	@Test
	void everyMixinIsInItsConfig() throws IOException {
		Set<String> listed = new TreeSet<>();
		Set<String> written = new TreeSet<>();
		for (Path project : PROJECTS) {
			for (Path file : files(project.resolve("resources"), ".mixins.json")) {
				JsonObject config = json(file);
				for (String name : mixins(config)) listed.add(config.get("package").getAsString() + "." + name);
			}
			Path java = project.resolve("java");
			for (Path file : files(java, ".java")) {
				if (!Files.readString(file).contains("\n@Mixin(")) continue;
				written.add(java.relativize(file).toString().replace(".java", "").replace('\\', '.').replace('/', '.'));
			}
		}

		assertFalse(written.isEmpty(), "the mixins were not found");
		assertEquals(written, listed);
	}

	private static List<String> mixins(final JsonObject config) {
		List<String> names = new ArrayList<>();
		for (String side : List.of("mixins", "client", "server")) {
			if (config.get(side) instanceof JsonArray array) {
				for (JsonElement name : array) names.add(name.getAsString());
			}
		}
		return names;
	}
}
