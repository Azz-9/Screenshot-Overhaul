package me.Azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

/** What happens when the user chooses another directory. */
class ScreenshotLibraryTest extends GameTestSupport {

	/** Changes the option to a directory that has one image. */
	private Path chooseDirectoryWith(final String image) {
		Path directory = temp.toAbsolutePath().normalize().resolve("other");
		writePng(directory.resolve(image), null);
		Config.screenshotsDir.setValue(directory);
		return directory;
	}

	@Test
	void eachDirectoryKeepsItsStates() {
		screenshot("a.png");
		ScreenshotLibrary.states().setFavorite("a.png", true);

		chooseDirectoryWith("b.png");
		ScreenshotLibrary.onScreenshotsDirectoryChanged();
		assertFalse(ScreenshotLibrary.states().isFavorite("a.png"));
		ScreenshotLibrary.states().setFavorite("b.png", true);

		Config.screenshotsDir.setValue(screenshotsDir);
		ScreenshotLibrary.onScreenshotsDirectoryChanged();
		assertTrue(ScreenshotLibrary.states().isFavorite("a.png"));
		assertFalse(ScreenshotLibrary.states().isFavorite("b.png"));

		chooseDirectoryWith("b.png");
		ScreenshotLibrary.onScreenshotsDirectoryChanged();
		assertTrue(ScreenshotLibrary.states().isFavorite("b.png"));
	}

	@Test
	void aDirectoryThatWasDeletedIsNotCreatedAgain() throws IOException {
		Files.delete(screenshotsDir);

		chooseDirectoryWith("b.png");
		ScreenshotLibrary.onScreenshotsDirectoryChanged();

		assertFalse(Files.exists(screenshotsDir));
	}

	@Test
	void theListReadsTheNewDirectory() {
		screenshot("a.png");
		loadScreenshotList();

		Path directory = chooseDirectoryWith("b.png");
		ScreenshotLibrary.onScreenshotsDirectoryChanged();

		await("the new directory", () -> ScreenshotLibrary.list().isLoaded());
		assertEquals(List.of(directory.resolve("b.png").toFile()), ScreenshotLibrary.list().getScreenshots().stream().map(Screenshot::file).toList());
	}
}
