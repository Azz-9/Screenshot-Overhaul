package me.Azz_9.screenshot_overhaul.client.recycleBin;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.DeleteScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

/** From the gallery to the recycle bin and back, with the states of the screenshots. */
class DeletionTest extends GameTestSupport {

	private static final String PANORAMA = "pano";

	/** A panorama with {@code count} faces in {@code folder}. */
	private Panorama panorama(final String folder, final int count) {
		UUID id = UUID.randomUUID();
		Screenshot[] faces = new Screenshot[6];
		for (int i = 0; i < count; i++) {
			Metadata metadata = Metadata.empty();
			metadata.setPanoramaId(id.toString());
			metadata.setPanoramaFace(i);
			faces[i] = screenshot(folder + "/panorama_" + i + ".png", metadata);
		}
		return new Panorama(id, screenshotsDir.resolve(folder).toFile(), faces);
	}

	private static RecycleBinItem onlyItem() {
		List<RecycleBinItem> items = RecycleBin.load();
		assertEquals(1, items.size());
		return items.getFirst();
	}

	private static List<Path> files(final Panorama panorama) {
		List<Path> files = new ArrayList<>();
		for (Screenshot face : panorama.presentFaces()) files.add(face.file().toPath());
		return files;
	}

	// ---------------------------------------------------------------- with the recycle bin

	@Test
	void aDeletedScreenshotCanBeRestoredWithItsStates() {
		Metadata metadata = Metadata.empty();
		metadata.setWorldName("World");
		Screenshot screenshot = screenshot("dir/a.png", metadata);
		String path = screenshot.pathRelativeToScreenshotDir();
		ScreenshotLibrary.states().setFavorite(path, true);
		ScreenshotLibrary.states().setHiddenFromMap(path, true);

		assertTrue(DeleteScreenshot.delete(screenshot));

		assertFalse(screenshot.file().exists());
		assertFalse(ScreenshotLibrary.states().isFavorite(path));
		RecycleBinItem item = onlyItem();
		assertEquals("a.png", item.name());
		assertEquals(path, item.originalPath());
		assertEquals(metadata, item.images().getFirst().getMetadata());
		assertNull(item.panorama());

		assertTrue(RecycleBin.restore(item));
		game.runTasks();

		assertTrue(screenshot.file().exists());
		assertTrue(ScreenshotLibrary.states().isFavorite(path));
		assertTrue(ScreenshotLibrary.states().isHiddenFromMap(path));
		assertEquals(List.of(), RecycleBin.load());
	}

	@Test
	void aDeletedPanoramaCanBeRestoredWithItsStates() {
		Panorama panorama = panorama(PANORAMA, 6);
		String face = panorama.presentFaces().getFirst().pathRelativeToScreenshotDir();
		ScreenshotLibrary.states().setFavorite(PANORAMA, true);
		ScreenshotLibrary.states().setHiddenFromMap(face, true);

		assertTrue(DeleteScreenshot.deletePanorama(panorama));

		assertFalse(panorama.folder().exists());
		assertFalse(ScreenshotLibrary.states().isFavorite(PANORAMA));
		assertFalse(ScreenshotLibrary.states().isHiddenFromMap(face));
		RecycleBinItem item = onlyItem();
		assertEquals(PANORAMA, item.name());
		assertNotNull(item.panorama());
		assertEquals(item.images(), item.panorama().presentFaces());

		assertTrue(RecycleBin.restore(item));
		game.runTasks();

		assertTrue(files(panorama).stream().allMatch(Files::exists));
		assertTrue(ScreenshotLibrary.states().isFavorite(PANORAMA));
		assertTrue(ScreenshotLibrary.states().isHiddenFromMap(face));
	}

	@Test
	void anIncompletePanoramaIsShownAsImages() {
		assertTrue(DeleteScreenshot.deletePanorama(panorama(PANORAMA, 4)));

		RecycleBinItem item = onlyItem();
		assertNull(item.panorama());
		assertEquals(4, item.images().size());
	}

	@Test
	void theFolderOfAPanoramaStaysWhenItHoldsSomethingElse() throws IOException {
		Panorama panorama = panorama(PANORAMA, 6);
		Path other = Files.createFile(screenshotsDir.resolve(PANORAMA).resolve("notes.txt"));

		assertTrue(DeleteScreenshot.deletePanorama(panorama));
		assertTrue(Files.exists(other));
	}

	@Test
	void aScreenshotThatCannotBeMovedKeepsItsStates() throws IOException {
		Screenshot screenshot = screenshot("a.png");
		ScreenshotLibrary.states().setFavorite("a.png", true);
		Files.delete(screenshot.file().toPath());

		assertFalse(DeleteScreenshot.delete(screenshot));
		assertTrue(ScreenshotLibrary.states().isFavorite("a.png"));
	}

	@Test
	void anItemCanBeDeletedForGood() {
		DeleteScreenshot.delete(screenshot("a.png"));

		assertTrue(RecycleBin.deletePermanently(onlyItem()));
		assertEquals(List.of(), RecycleBin.load());
	}

	// ---------------------------------------------------------------- without it

	@Test
	void aScreenshotIsDeletedForGoodWithoutTheRecycleBin() {
		Config.useRecycleBin.setValue(false);
		Screenshot screenshot = screenshot("a.png");
		ScreenshotLibrary.states().setFavorite("a.png", true);

		assertTrue(DeleteScreenshot.delete(screenshot.file()));

		assertFalse(screenshot.file().exists());
		assertFalse(ScreenshotLibrary.states().isFavorite("a.png"));
		assertEquals(List.of(), RecycleBin.load());
		assertFalse(DeleteScreenshot.delete(screenshot), "already deleted");
	}

	@Test
	void aPanoramaIsDeletedForGoodWithoutTheRecycleBin() {
		Config.useRecycleBin.setValue(false);
		Panorama panorama = panorama(PANORAMA, 6);

		assertTrue(DeleteScreenshot.deletePanorama(panorama));
		assertFalse(panorama.folder().exists());
	}

	/** As with the recycle bin: the faces are gone, so the gallery must not show the panorama again. */
	@Test
	void aPanoramaIsDeletedForGoodEvenWhenItsFolderStays() throws IOException {
		Config.useRecycleBin.setValue(false);
		Panorama panorama = panorama(PANORAMA, 6);
		Files.createFile(screenshotsDir.resolve(PANORAMA).resolve("notes.txt"));

		assertTrue(DeleteScreenshot.deletePanorama(panorama));
	}
}
