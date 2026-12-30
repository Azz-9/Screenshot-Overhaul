package me.Azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;


class ScreenshotStatesTest {

	@TempDir
	Path directory;

	private ScreenshotStates states;

	@BeforeEach
	void createStates() {
		states = new ScreenshotStates(directory);
	}

	private Path statesFile() {
		return directory.resolve("screenshot-states.json");
	}

	private void createFile(final String name) throws IOException {
		Files.createFile(directory.resolve(name));
	}

	private JsonObject savedStates() throws IOException {
		return JsonParser.parseString(Files.readString(statesFile())).getAsJsonObject();
	}

	@Test
	void aScreenshotHasNoStateByDefault() {
		assertFalse(states.isFavorite("a.png"));
		assertFalse(states.isHiddenFromMap("a.png"));
	}

	@Test
	void theTwoStatesAreIndependent() {
		states.setFavorite("a.png", true);
		states.setHiddenFromMap("a.png", true);
		states.setFavorite("a.png", false);
		states.setHiddenFromMap("b.png", true);

		assertFalse(states.isFavorite("a.png"));
		assertTrue(states.isHiddenFromMap("a.png"));
		assertFalse(states.isFavorite("b.png"));

		states.remove("a.png");
		assertFalse(states.isHiddenFromMap("a.png"));
	}

	@Test
	void theStatesFollowARenamedFile() {
		states.setFavorite(Path.of("dir/a.png").toString(), true);

		states.changeAbsoluteFilePath(directory.resolve("dir/a.png"), directory.resolve("dir/b.png"));

		assertFalse(states.isFavorite(Path.of("dir/a.png").toString()));
		assertTrue(states.isFavorite(Path.of("dir/b.png").toString()));

		states.changeFilePath("unknown.png", "other.png");
		assertFalse(states.isFavorite("other.png"));
	}

	@Test
	void theStatesAreReadAsTheyWereSaved() throws IOException {
		createFile("a.png");
		createFile("b.png");
		states.setFavorite("a.png", true);
		states.setHiddenFromMap("b.png", true);
		states.save();

		createStates();
		states.load();

		assertTrue(states.isFavorite("a.png"));
		assertFalse(states.isFavorite("b.png"));
		assertTrue(states.isHiddenFromMap("b.png"));
	}

	@Test
	void onlyTheUsefulStatesAreSaved() throws IOException {
		createFile("favorite.png");
		createFile("nothing.png");
		states.setFavorite("favorite.png", true);
		states.setFavorite("nothing.png", false);
		states.setFavorite("deleted.png", true);

		states.save();

		assertEquals(Set.of("favorite.png"), savedStates().keySet());
	}

	@Test
	void anEmptyFileHasNoState() throws IOException {
		states.setFavorite("a.png", true);
		Files.createFile(statesFile());

		states.load();

		assertFalse(states.isFavorite("a.png"));
	}

	@Test
	void aBrokenFileDoesNotStopTheGame() throws IOException {
		Files.writeString(statesFile(), "{\"a.png\": ");

		assertDoesNotThrow(states::load);
		assertFalse(states.isFavorite("a.png"));
	}
}
