package me.Azz_9.screenshot_overhaul.client.config;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.client.config.Config.Resolution2D;
import me.Azz_9.screenshot_overhaul.testing.FakeMinecraft;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;
import me.azz_9.flex_lib.config.ConfigEntry;

class ConfigTest extends GameTestSupport {

	private static JsonObject savedConfig() throws IOException {
		return JsonParser.parseString(Files.readString(Config.CONFIG.file())).getAsJsonObject();
	}

	// ---------------------------------------------------------------- values

	@Test
	void aPatternThatIsInvalidIsReplacedByTheDefault() {
		Config.screenshotsFileName.setValue("<year>/shot");
		assertEquals("<year>/shot", Config.screenshotsFileName.value());

		Config.screenshotsFileName.setValue("<nope>");
		Config.advancementFileName.setValue("");
		Config.panoramaFolderName.setValue("../a");
		assertEquals(Config.DEFAULT_SCREENSHOTS_FILE_NAME, Config.screenshotsFileName.value());
		assertEquals(Config.DEFAULT_SCREENSHOTS_FILE_NAME, Config.advancementFileName.value());
		assertEquals(Config.DEFAULT_PANORAMA_FOLDER_NAME, Config.panoramaFolderName.value());
	}

	@Test
	void theResolutionStaysInWhatTheWindowAccepts() {
		Config.screenshotResolution.setValue(new Resolution2D(0, 100_000));
		assertEquals(new Resolution2D(Config.MIN_WINDOW_SIZE, Config.MAX_WINDOW_SIZE), Config.screenshotResolution.value());
		assertEquals("1920x1080", Resolution2D.fullHD().toString());
	}

	@Test
	void theCustomResolutionIsOnlyUsedInAWorld() {
		Config.useCustomResolution.setValue(true);
		assertFalse(Config.allowCustomResolution());
	}

	// ---------------------------------------------------------------- directories

	@Test
	void theScreenshotsDirectoryIsStoredRelativeAndCreated() {
		Path directory = temp.toAbsolutePath().normalize().resolve("new").resolve("shots");
		Config.screenshotsDir.setValue(directory);

		assertFalse(Config.screenshotsDir.value().isAbsolute());
		assertEquals(directory, Config.getAbsoluteScreenshotsDir());
		assertTrue(Files.isDirectory(directory));

		Config.screenshotsDir.resetToDefault();
		assertEquals(FakeMinecraft.GAME_DIRECTORY.resolve("screenshots"), Config.getAbsoluteScreenshotsDir());
	}

	@Test
	void theRecycleBinFollowsTheScreenshotsUnlessItWasChosen() {
		assertEquals(screenshotsDir.resolveSibling("shots_recycle_bin"), Config.getAbsoluteRecycleBinDir());

		Path chosen = screenshotsDir.resolveSibling("trash");
		Config.recycleBinDir.setValue(chosen);
		assertEquals(chosen, Config.getAbsoluteRecycleBinDir());
	}

	/** Only possible by editing the file: the bin would hide every screenshot. */
	@Test
	void theRecycleBinIsNeverTheScreenshotsDirectory() {
		Config.recycleBinDir.setValue(screenshotsDir);
		assertEquals(screenshotsDir.resolveSibling("shots_recycle_bin"), Config.getAbsoluteRecycleBinDir());
	}

	// ---------------------------------------------------------------- file

	@Test
	void everythingIsReadAsItWasSaved() throws IOException {
		UUID panorama = UUID.randomUUID();
		Config.screenshotResolution.setValue(new Resolution2D(800, 600));
		Config.selectedPanoramaUUID.setValue(Optional.of(panorama));
		Config.previewPlacement.setValue(Config.PreviewPlacement.TOP_LEFT);
		Config.recycleBinDir.setValue(screenshotsDir.resolveSibling("trash"));
		Config.CONFIG.save();

		Config.CONFIG.allEntries().forEach(ConfigEntry::resetToDefault);
		Config.CONFIG.load();

		assertEquals(new Resolution2D(800, 600), Config.screenshotResolution.value());
		assertEquals(Optional.of(panorama), Config.selectedPanoramaUUID.value());
		assertEquals(Config.PreviewPlacement.TOP_LEFT, Config.previewPlacement.value());
		assertEquals(screenshotsDir, Config.getAbsoluteScreenshotsDir());
		assertEquals(screenshotsDir.resolveSibling("trash"), Config.getAbsoluteRecycleBinDir());
	}

	@Test
	void aFileFromAnOldVersionIsMigrated() throws IOException {
		Files.writeString(Config.CONFIG.file(), "{\"screenshotsFileName\": \"<year>\", \"showPreview\": false, \"screenshotResolution\": {\"width\": 10, \"height\": 20}}");

		Config.CONFIG.load();

		assertEquals("<year>", Config.screenshotsFileName.value());
		assertFalse(Config.showPreview.value());
		assertEquals(new Resolution2D(10, 20), Config.screenshotResolution.value());
		assertFalse(savedConfig().has("showPreview"));
		assertTrue(savedConfig().has("show_preview"));
	}

	@Test
	void aValueThatCannotBeReadIsTheDefault() throws IOException {
		Files.writeString(Config.CONFIG.file(), "{\"selected_panorama_uuid\": \"nope\", \"screenshot_resolution\": 3, \"screenshots_dir\": \"a\\u0000b\", \"show_preview\": false}");

		Config.CONFIG.load();

		assertEquals(Optional.empty(), Config.selectedPanoramaUUID.value());
		assertEquals(Resolution2D.QHD(), Config.screenshotResolution.value());
		assertEquals(Path.of("screenshots"), Config.screenshotsDir.value());
		assertFalse(Config.showPreview.value(), "the others are still read");
	}
}
