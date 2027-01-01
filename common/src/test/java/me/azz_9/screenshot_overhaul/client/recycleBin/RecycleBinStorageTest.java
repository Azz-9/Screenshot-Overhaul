package me.azz_9.screenshot_overhaul.client.recycleBin;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Info;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Kind;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Restored;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Source;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.StoredFile;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.StoredItem;

/** The files are texts: the storage never looks at what they hold. */
class RecycleBinStorageTest {

	private static final String INFO = "recycled_item.json";

	@TempDir
	Path temp;

	private Path bin;
	private Path screenshots;
	private RecycleBinStorage storage;

	@BeforeEach
	void createStorage() throws IOException {
		bin = temp.resolve("bin");
		screenshots = Files.createDirectory(temp.resolve("shots"));
		storage = new RecycleBinStorage(bin, screenshots);
	}

	/** A file whose content is its own path. */
	private Source source(final String path) throws IOException {
		Path file = screenshots.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, path);
		return new Source(file, screenshots.relativize(file).toString(), false, false);
	}

	private void recycleScreenshot(final String path) throws IOException {
		Source source = source(path);
		storage.recycle(Kind.SCREENSHOT, source.originalPath(), false, List.of(source));
	}

	private void recyclePanorama(final String folder, final String... files) throws IOException {
		Source[] sources = new Source[files.length];
		for (int i = 0; i < files.length; i++) sources[i] = source(files[i]);
		storage.recycle(Kind.PANORAMA, folder, false, List.of(sources));
	}

	private StoredItem onlyItem() throws IOException {
		List<StoredItem> items = storage.list();
		assertEquals(1, items.size());
		return items.getFirst();
	}

	private static Set<String> filesIn(final Path directory) throws IOException {
		try (Stream<Path> files = Files.walk(directory)) {
			return files.filter(Files::isRegularFile)
					.map(file -> directory.relativize(file).toString().replace('\\', '/'))
					.collect(Collectors.toSet());
		}
	}

	private void assertBinIsEmpty() throws IOException {
		try (Stream<Path> files = Files.list(bin)) {
			assertEquals(List.of(), files.toList());
		}
	}

	private static String portable(final String path) {
		return path.replace('\\', '/');
	}

	// ---------------------------------------------------------------- recycle

	@Test
	void aScreenshotIsMovedWithWhatIsNeededToRestoreIt() throws IOException {
		Source file = source("world/a.png");
		long before = System.currentTimeMillis();

		storage.recycle(Kind.SCREENSHOT, file.originalPath(), true, List.of(new Source(file.file(), file.originalPath(), true, true)));

		assertFalse(Files.exists(file.file()));
		StoredItem item = onlyItem();
		Info info = item.info();
		assertEquals(Kind.SCREENSHOT, info.kind());
		assertEquals("world/a.png", info.originalPath(), "the same on every system");
		assertTrue(info.favorite());
		assertTrue(info.deletedAt() >= before && info.deletedAt() <= System.currentTimeMillis());
		assertEquals(List.of(new StoredFile("a.png", "world/a.png", true, true)), info.files());
		assertEquals("world/a.png", Files.readString(item.pathOf(info.files().getFirst())));
	}

	@Test
	void twoScreenshotsOfTheSameNameAreTwoItems() throws IOException {
		recycleScreenshot("a.png");
		recycleScreenshot("a.png");

		assertEquals(2, storage.list().size());
	}

	@Test
	void theFacesOfTheSameNameAreAllKept() throws IOException {
		recyclePanorama("pano", "pano/a.png", "other/a.png");

		StoredItem item = onlyItem();
		assertEquals(List.of("a.png", "1_a.png"), item.info().files().stream().map(StoredFile::name).toList());
		for (StoredFile file : item.info().files()) {
			assertEquals(file.originalPath(), Files.readString(item.pathOf(file)));
		}
	}

	@Test
	void nothingMovesWhenAFileCannot() throws IOException {
		Source present = source("pano/a.png");
		Source missing = new Source(screenshots.resolve("pano/b.png"), "pano/b.png", false, false);

		assertThrows(IOException.class, () -> storage.recycle(Kind.PANORAMA, "pano", false, List.of(present, missing)));

		assertEquals("pano/a.png", Files.readString(present.file()));
		assertBinIsEmpty();
	}

	@Test
	void anItemHasAtLeastOneFile() {
		assertThrows(IOException.class, () -> storage.recycle(Kind.PANORAMA, "pano", false, List.of()));
		assertFalse(Files.exists(bin));
	}

	// ---------------------------------------------------------------- list

	@Test
	void aBinThatDoesNotExistIsEmpty() throws IOException {
		assertEquals(List.of(), storage.list());
	}

	@Test
	void whatTheModDidNotWriteIsIgnored() throws IOException {
		recycleScreenshot("a.png");
		Files.writeString(bin.resolve("file.txt"), "");
		Files.createDirectories(bin.resolve("directory"));
		writeInfo("not_json", "not json {");
		writeInfo("empty", "");
		writeInfo("incomplete", "{\"kind\": \"SCREENSHOT\"}");
		writeInfo("unknown_kind", "{\"kind\": \"VIDEO\", \"originalPath\": \"a.png\", \"files\": []}");

		assertEquals("a.png", onlyItem().info().originalPath());
	}

	private void writeInfo(final String directory, final String json) throws IOException {
		Files.writeString(Files.createDirectories(bin.resolve(directory)).resolve(INFO), json);
	}

	@Test
	void aNameThatLeadsOutOfTheItemIsIgnored() throws IOException {
		Files.createDirectories(bin);
		Files.writeString(bin.resolve("precious.png"), "");
		writeInfo("item", """
				{"kind": "SCREENSHOT", "originalPath": "a.png", "deletedAt": 1, "favorite": false, "files": [
					{"name": "../precious.png", "originalPath": "a.png"},
					{"name": "..", "originalPath": "a.png"},
					{"name": "", "originalPath": "a.png"},
					{"originalPath": "a.png"}
				]}""");

		assertEquals(List.of(), storage.list());
	}

	@Test
	void onlyTheFilesThatAreStillThereAreListed() throws IOException {
		recyclePanorama("pano", "pano/a.png", "pano/b.png");
		StoredItem item = onlyItem();

		Files.delete(item.pathOf(item.info().files().getFirst()));
		assertEquals(List.of("b.png"), onlyItem().info().files().stream().map(StoredFile::name).toList());

		Files.delete(item.pathOf(item.info().files().getLast()));
		assertEquals(List.of(), storage.list());
	}

	// ---------------------------------------------------------------- restore

	@Test
	void aScreenshotGoesBackWhereItWas() throws IOException {
		recycleScreenshot("world/a.png");
		Files.delete(screenshots.resolve("world"));
		StoredItem item = onlyItem();

		Restored restored = storage.restore(item);

		assertEquals("world/a.png", portable(restored.path()));
		assertEquals(List.of("world/a.png"), restored.files().values().stream().map(RecycleBinStorageTest::portable).toList());
		assertEquals("world/a.png", Files.readString(screenshots.resolve("world/a.png")));
		assertBinIsEmpty();
	}

	@Test
	void aScreenshotWhoseNameIsTakenGetsAnother() throws IOException {
		recycleScreenshot("a.b.png");
		Files.writeString(screenshots.resolve("a.b.png"), "new");
		Files.writeString(screenshots.resolve("a.b (1).png"), "new too");

		Restored restored = storage.restore(onlyItem());

		assertEquals("a.b (2).png", restored.path());
		assertEquals(List.of("a.b (2).png"), List.copyOf(restored.files().values()));
		assertEquals("new", Files.readString(screenshots.resolve("a.b.png")));
		assertEquals("a.b.png", Files.readString(screenshots.resolve("a.b (2).png")));
	}

	@Test
	void aPanoramaGoesBackWhereItWas() throws IOException {
		recyclePanorama("pano", "pano/a.png", "other/b.png");

		assertEquals("pano", storage.restore(onlyItem()).path());
		assertEquals(Set.of("pano/a.png", "other/b.png"), filesIn(screenshots));
	}

	@Test
	void aPanoramaStaysWholeWhenAFaceIsTaken() throws IOException {
		recyclePanorama("pano", "pano/a.png", "pano/b.png");
		source("pano/b.png");

		assertEquals("pano (1)", storage.restore(onlyItem()).path());
		assertEquals(Set.of("pano/b.png", "pano (1)/a.png", "pano (1)/b.png"), filesIn(screenshots));
	}

	@Test
	void aPanoramaWithoutFolderGetsOneWhenAFaceIsTaken() throws IOException {
		recyclePanorama("", "a.png", "b.png");
		source("a.png");

		assertEquals("panorama", storage.restore(onlyItem()).path());
		assertEquals(Set.of("a.png", "panorama/a.png", "panorama/b.png"), filesIn(screenshots));
	}

	// ---------------------------------------------------------------- delete

	@Test
	void anItemIsDeletedForGood() throws IOException {
		recycleScreenshot("a.png");

		storage.delete(onlyItem());

		assertBinIsEmpty();
		assertEquals(Set.of(), filesIn(screenshots));
	}

	@Test
	void theFilesOfOthersAreNotDeleted() throws IOException {
		recycleScreenshot("a.png");
		StoredItem item = onlyItem();
		Files.writeString(item.directory().resolve("notes.txt"), "");

		storage.delete(item);

		assertEquals(List.of(), storage.list());
		assertEquals(Set.of("notes.txt"), filesIn(item.directory()));
	}
}
