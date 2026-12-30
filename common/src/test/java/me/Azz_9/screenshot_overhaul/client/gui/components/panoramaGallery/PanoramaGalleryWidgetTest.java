package me.Azz_9.screenshot_overhaul.client.gui.components.panoramaGallery;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.content.PanoramaEntryWidget;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.testing.GuiTestSupport;
import me.azz_9.flex_lib.client.screen.FlexScreen;

class PanoramaGalleryWidgetTest extends GuiTestSupport {

	private Panorama panorama(final String folder, final int count, final long timestamp) {
		UUID id = UUID.randomUUID();
		Screenshot[] faces = new Screenshot[6];
		for (int i = 0; i < count; i++) {
			Metadata metadata = Metadata.empty();
			metadata.setPanoramaId(id.toString());
			metadata.setPanoramaFace(i);
			metadata.setTimestamp(timestamp);
			metadata.setWorldName("World");
			faces[i] = screenshot(folder + "/panorama_" + i + ".png", metadata);
		}
		return new Panorama(id, screenshotsDir.resolve(folder).toFile(), faces);
	}

	private PanoramaEntryWidget entry(final Panorama panorama) {
		return show(new PanoramaEntryWidget(panorama, null, _ -> {
		}));
	}

	private static NameWidget name(final PanoramaEntryWidget entry) {
		return findAll(entry, NameWidget.class).getFirst();
	}

	@Test
	void anEntryDescribesItsFaces() {
		PanoramaEntryWidget entry = entry(panorama("dir/pano", 6, 5));

		assertEquals("pano", entry.getName());
		assertEquals("dir", entry.getFolder());
		assertEquals(5, entry.getTimestampOrLastModified());
		assertEquals("World", entry.getWorldName());
		assertNull(entry.getServerIp());
	}

	@Test
	void aRenamedFolderStaysFavorite() {
		ScreenshotLibrary.states().setFavorite("pano", true);
		PanoramaEntryWidget entry = entry(panorama("pano", 6, 1));

		type(name(entry), "renamed");
		assertTrue(entry.hasChanged());
		assertTrue(entry.isValid());
		entry.commitChanges();

		assertTrue(Files.exists(screenshotsDir.resolve("renamed/panorama_0.png")));
		assertTrue(ScreenshotLibrary.states().isFavorite("renamed"));
	}

	/** They are hidden when the panorama is taken: six images at the same place would cover the map. */
	@Test
	void theFacesOfARenamedFolderStayHiddenFromTheMap() {
		ScreenshotLibrary.states().setHiddenFromMap(nativePath("pano/panorama_0.png"), true);
		PanoramaEntryWidget entry = entry(panorama("pano", 6, 1));

		type(name(entry), "renamed");
		entry.commitChanges();

		assertTrue(ScreenshotLibrary.states().isHiddenFromMap(nativePath("renamed/panorama_0.png")));
	}

	@Test
	void aNameThatIsTakenCannotBeSaved() {
		panorama("other", 1, 1);
		PanoramaEntryWidget entry = entry(panorama("pano", 6, 1));

		type(name(entry), "other");
		assertFalse(entry.isValid());

		entry.revertChanges();
		assertTrue(entry.isValid());
		assertFalse(entry.hasChanged());
	}

	@Test
	void theCompletePanoramasAreShown() {
		panorama("old", 6, 1);
		Panorama recent = panorama("recent", 6, 2);
		panorama("incomplete", 5, 3);
		loadScreenshotList();
		PanoramaGalleryWidget gallery = show(new PanoramaGalleryWidget(null, null, _ -> {
		}, () -> {
		}, FlexScreen.class));

		refresh(gallery);
		assertEquals(List.of("recent", "old"), names(gallery));

		PanoramaEntryWidget edited = gallery.getEntries().getFirst();
		type(name(edited), "edited");
		refresh(gallery);
		assertSame(edited, gallery.getEntries().getFirst(), "it is being edited");

		assertSame(edited, gallery.removeEntry(recent));
		assertEquals(List.of("old"), names(gallery));
		assertNull(gallery.removeEntry(recent));

		gallery.restoreEntry(edited);
		gallery.restoreEntry(edited);
		assertEquals(List.of("edited", "old"), names(gallery));
	}

	private void refresh(final PanoramaGalleryWidget gallery) {
		List<Boolean> done = new ArrayList<>();
		gallery.refresh(false, () -> done.add(true));
		awaitTasks("the refresh", () -> !done.isEmpty());
	}

	private static List<String> names(final PanoramaGalleryWidget gallery) {
		return gallery.getEntries().stream().map(PanoramaEntryWidget::getName).toList();
	}
}
