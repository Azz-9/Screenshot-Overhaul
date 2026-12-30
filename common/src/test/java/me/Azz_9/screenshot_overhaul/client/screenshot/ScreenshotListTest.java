package me.Azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

/** The list reads and watches the directory from its own threads, hence the waits. */
class ScreenshotListTest extends GameTestSupport {

	private final AtomicInteger changeCount = new AtomicInteger();
	private ScreenshotList list;

	@BeforeEach
	void createList() {
		list = new ScreenshotList(() -> screenshotsDir, Config::getAbsoluteRecycleBinDir, game, changeCount::incrementAndGet);
	}

	@AfterEach
	void stopWatching() {
		list.stopWatching();
	}

	private Set<String> paths() {
		return list.getScreenshots().stream()
				.map(screenshot -> screenshot.pathRelativeToScreenshotDir().replace('\\', '/'))
				.collect(Collectors.toSet());
	}

	private static Metadata face(final String panoramaId, final int face) {
		Metadata metadata = Metadata.empty();
		metadata.setPanoramaId(panoramaId);
		metadata.setPanoramaFace(face);
		return metadata;
	}

	// ---------------------------------------------------------------- reading

	@Test
	void theImagesOfEveryFolderAreListed() throws IOException {
		Metadata metadata = Metadata.empty();
		metadata.setWorldName("World");
		screenshot("a.png", metadata);
		screenshot("dir/deep/B.PNG");
		Files.writeString(screenshotsDir.resolve("notes.txt"), "");
		Files.writeString(screenshotsDir.resolve("broken.png"), "this is not an image");
		Files.createDirectory(screenshotsDir.resolve("folder.png"));

		load(list);

		assertEquals(Set.of("a.png", "dir/deep/B.PNG", "broken.png"), paths());
		for (Screenshot screenshot : list.getScreenshots()) {
			assertEquals(screenshot.file().getName().equals("a.png") ? metadata : Metadata.empty(), screenshot.getMetadata());
		}
	}

	@Test
	void theRecycleBinIsSkippedInTheScreenshotsDirectory() {
		Config.recycleBinDir.setValue(screenshotsDir.resolve("bin"));
		screenshot("a.png");
		screenshot("bin/deleted.png");

		load(list);

		assertEquals(Set.of("a.png"), paths());
	}

	@Test
	void theCallbacksWaitForTheEndOfTheReading() {
		load(list);
		screenshot("a.png");
		List<Integer> sizes = new ArrayList<>();

		list.reloadAsync();
		list.whenScreenshotsLoaded(screenshots -> sizes.add(screenshots.size()));
		awaitTasks("the reading", () -> !sizes.isEmpty());
		// at once when there is nothing to wait for
		list.whenScreenshotsLoaded(screenshots -> sizes.add(screenshots.size()));

		assertEquals(List.of(1, 1), sizes);
	}

	// ---------------------------------------------------------------- panoramas

	@Test
	void theFacesAreGroupedById() {
		UUID first = UUID.randomUUID();
		UUID second = UUID.randomUUID();
		for (int i = 0; i < 6; i++) {
			assertTrue(screenshot("first/" + i + ".png", face(first.toString(), i)).file().setLastModified(1_000_000));
		}
		assertTrue(screenshot("second/3.png", face(second.toString(), 3)).file().setLastModified(2_000_000));
		screenshot("second/out_of_range.png", face(second.toString(), 6));
		screenshot("wrong_id.png", face("nope", 0));
		screenshot("a.png");

		load(list);
		List<Panorama> panoramas = list.getPanoramas();

		assertEquals(List.of(second, first), panoramas.stream().map(Panorama::uuid).toList(), "the newest first");
		assertEquals(List.of("second", "first"), panoramas.stream().map(Panorama::folderName).toList());
		assertFalse(panoramas.getFirst().isComplete());
		assertEquals(1, panoramas.getFirst().presentFaces().size());
		assertTrue(panoramas.getLast().isComplete());
	}

	// ---------------------------------------------------------------- watching

	@Test
	void theChangesOfTheDirectoryAreFollowed() throws IOException {
		Path old = screenshot("old.png").file().toPath();
		load(list);
		List<List<Screenshot>> changes = new ArrayList<>();
		list.setOnChangeListener(changes::add);

		Metadata metadata = Metadata.empty();
		metadata.setX(7);
		screenshot("new.png", metadata);
		await("the new file", () -> paths().equals(Set.of("old.png", "new.png")));
		assertEquals(7, list.getScreenshots().getLast().getMetadata().getX());

		Files.delete(old);
		await("the deletion", () -> paths().equals(Set.of("new.png")));

		awaitTasks("the listener", () -> !changes.isEmpty() && changes.getLast().size() == 1);
		assertTrue(changeCount.get() >= 2, "one per file");
	}

	@Test
	void theFoldersCreatedLaterAreFollowedToo() {
		load(list);

		screenshot("dir/deep/a.png");
		await("the file of a new folder", () -> paths().equals(Set.of("dir/deep/a.png")));

		screenshot("dir/deep/b.png");
		await("a file added later", () -> paths().equals(Set.of("dir/deep/a.png", "dir/deep/b.png")));
	}

	/** Beyond some number of waiting events, the system drops them all and only tells that there were too many. */
	@Test
	void aBurstOfFilesIsFollowedToo() throws Exception {
		CompletableFuture<Void> busy = new CompletableFuture<>();
		CompletableFuture<Void> released = new CompletableFuture<>();
		list = new ScreenshotList(() -> screenshotsDir, Config::getAbsoluteRecycleBinDir, task -> {
			if (Thread.currentThread().getName().equals("screenshot-watcher")) {
				busy.complete(null);
				released.join();
			}
			game.execute(task);
		}, changeCount::incrementAndGet);
		Path old = screenshot("old.png").file().toPath();
		load(list);

		screenshot("first.png");
		await("the watcher to be busy", busy::isDone);
		Set<String> expected = new HashSet<>(Set.of("first.png", "dir/deep/a.png"));
		Files.delete(old);
		screenshot("dir/deep/a.png");
		for (int i = 0; i < 600; i++) {
			screenshot("burst_" + i + ".png");
			expected.add("burst_" + i + ".png");
		}
		Thread.sleep(300); // the time for the events to arrive
		released.complete(null);
		await("the burst", () -> paths().equals(expected));

		screenshot("later.png");
		screenshot("dir/deep/later.png");
		expected.addAll(Set.of("later.png", "dir/deep/later.png"));
		await("the files added later", () -> paths().equals(expected));
		assertEquals(expected.size(), list.getScreenshots().size(), "each one once");
	}

	@Test
	void theListFollowsTheOption() throws IOException {
		screenshot("a.png");
		load(list);

		screenshotsDir = Files.createDirectory(temp.toAbsolutePath().normalize().resolve("other"));
		Config.screenshotsDir.setValue(screenshotsDir);
		screenshot("b.png");
		load(list);
		assertEquals(Set.of("b.png"), paths());

		screenshot("c.png");
		await("a file of the new directory", () -> paths().equals(Set.of("b.png", "c.png")));
	}
}
