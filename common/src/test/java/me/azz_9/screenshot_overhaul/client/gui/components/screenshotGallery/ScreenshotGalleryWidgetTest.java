package me.azz_9.screenshot_overhaul.client.gui.components.screenshotGallery;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import me.azz_9.flex_lib.client.screen.FlexScreen;
import me.azz_9.screenshot_overhaul.client.gui.components.gallery.EntryToggleButton;
import me.azz_9.screenshot_overhaul.client.gui.components.gallery.content.NameWidget;
import me.azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.content.ScreenshotEntryWidget;
import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.azz_9.screenshot_overhaul.testing.GuiTestSupport;

/** The gallery and its entries: what is edited stays until it is saved or reverted. */
class ScreenshotGalleryWidgetTest extends GuiTestSupport {

	private ScreenshotGalleryWidget gallery;
	private int changes;

	private static Metadata at(final long timestamp) {
		Metadata metadata = Metadata.empty();
		metadata.setTimestamp(timestamp);
		return metadata;
	}

	private ScreenshotEntryWidget entry(final Screenshot screenshot) {
		return show(new ScreenshotEntryWidget(1f, screenshot, null, _ -> {
		}));
	}

	private static NameWidget name(final ScreenshotEntryWidget entry) {
		return findAll(entry, NameWidget.class).getFirst();
	}

	/** Shows the images of the directory: c, b then a, from the newest to the oldest. */
	private void openGallery() {
		for (String name : List.of("a", "b", "c")) screenshot(name + ".png", at(name.charAt(0)));
		loadScreenshotList();
		gallery = show(new ScreenshotGalleryWidget(_ -> changes++, null, _ -> {
		}, FlexScreen.class));
		refresh();
	}

	private void refresh() {
		List<Boolean> done = new ArrayList<>();
		gallery.refresh(false, () -> done.add(true));
		awaitTasks("the refresh", () -> !done.isEmpty());
	}

	private List<String> names() {
		return gallery.getEntries().stream().map(ScreenshotEntryWidget::getName).toList();
	}

	private Screenshot find(final String name) {
		return gallery.getEntries().stream().map(ScreenshotEntryWidget::getScreenshot)
				.filter(screenshot -> screenshot.file().getName().equals(name)).findFirst().orElseThrow();
	}

	// ---------------------------------------------------------------- entries

	@Test
	void aRenamedFileKeepsItsStates() {
		ScreenshotLibrary.states().setFavorite(nativePath("dir/a.png"), true);
		ScreenshotEntryWidget entry = entry(screenshot("dir/a.png"));
		assertFalse(entry.hasChanged());

		type(name(entry), "b.png");
		assertTrue(entry.hasChanged());
		assertTrue(entry.isValid());
		assertFalse(Files.exists(screenshotsDir.resolve("dir/b.png")), "not before it is saved");

		entry.commitChanges();
		assertTrue(Files.exists(screenshotsDir.resolve("dir/b.png")));
		assertFalse(Files.exists(screenshotsDir.resolve("dir/a.png")));
		assertTrue(ScreenshotLibrary.states().isFavorite(nativePath("dir/b.png")));
	}

	@Test
	void aNameThatIsTakenCannotBeSaved() {
		screenshot("b.png");
		ScreenshotEntryWidget entry = entry(screenshot("a.png"));

		type(name(entry), "b.png");
		assertFalse(entry.isValid());
		assertNotNull(name(entry).tooltip());

		type(name(entry), "a.png");
		assertTrue(entry.isValid(), "its own name is not taken");
		assertNull(name(entry).tooltip());
	}

	@Test
	void theExtensionCannotBeRemoved() {
		ScreenshotEntryWidget entry = entry(screenshot("a.png"));

		type(name(entry), "b.jpg");
		type(name(entry), "a/b:c.png");

		assertEquals("a.png", entry.getName());
	}

	@Test
	void theMetadataAreSavedWithTheName() throws Exception {
		ScreenshotEntryWidget entry = entry(screenshot("a.png"));
		entry.getScreenshot().getMetadata().setWorldName("World");
		type(name(entry), "b.png");
		assertTrue(entry.hasMetadataChanged());

		entry.commitChanges();

		assertEquals("World", MetadataUtils.read(screenshotsDir.resolve("b.png").toFile()).getWorldName());
	}

	@Test
	void whatIsNotSavedIsReverted() throws Exception {
		ScreenshotEntryWidget entry = entry(screenshot("a.png", at(1)));
		entry.getScreenshot().getMetadata().setTimestamp(2L);
		type(name(entry), "b.png");

		entry.revertChanges();

		assertFalse(entry.hasChanged());
		assertEquals("a.png", entry.getName());
		assertEquals(1, entry.getTimestampOrLastModified());
		assertEquals(at(1), MetadataUtils.read(entry.getScreenshot().file()));
	}

	@Test
	void anEditAfterARevertIsStillAChange() {
		ScreenshotEntryWidget entry = entry(screenshot("a.png", at(1)));
		entry.revertChanges();

		entry.getScreenshot().getMetadata().setTimestamp(2L);

		assertTrue(entry.hasChanged());
	}

	@Test
	void theDateIsTheOneOfTheFileWhenItIsNotKnown() {
		Screenshot screenshot = screenshot("a.png");
		assertTrue(screenshot.file().setLastModified(1_000_000));

		assertEquals(1_000_000, entry(screenshot).getTimestampOrLastModified());
	}

	@Test
	void theButtonsChangeTheStates() {
		ScreenshotEntryWidget entry = entry(screenshot("a.png"));
		List<EntryToggleButton> buttons = findAll(entry, EntryToggleButton.class);

		press(buttons.get(0));
		assertTrue(ScreenshotLibrary.states().isHiddenFromMap("a.png"));
		assertFalse(ScreenshotLibrary.states().isFavorite("a.png"));

		press(buttons.get(1));
		assertTrue(ScreenshotLibrary.states().isFavorite("a.png"));
	}

	// ---------------------------------------------------------------- neighbours

	@Test
	void theHiddenEntriesAreSkippedByTheNavigation() {
		openGallery();
		Screenshot a = find("a.png");
		Screenshot b = find("b.png");
		Screenshot c = find("c.png");
		assertEquals(List.of("c.png", "b.png", "a.png"), names());
		assertEquals(Optional.of(b), gallery.getNextVisibleScreenshot(c));
		assertEquals(Optional.of(b), gallery.getPreviousVisibleScreenshot(a));
		assertEquals(Optional.empty(), gallery.getPreviousVisibleScreenshot(c));
		assertEquals(Optional.empty(), gallery.getNextVisibleScreenshot(a));

		gallery.getEntries().get(1).hideFromGallery();
		assertEquals(Optional.of(a), gallery.getNextVisibleScreenshot(c));
		assertEquals(Optional.of(c), gallery.getPreviousVisibleScreenshot(a));

		Screenshot unknown = screenshot("unknown.png");
		assertEquals(Optional.empty(), gallery.getNextVisibleScreenshot(unknown));
		assertEquals(Optional.empty(), gallery.getPreviousVisibleScreenshot(unknown));
		assertNull(gallery.find(unknown));
	}

	// ---------------------------------------------------------------- refresh and deletion

	@Test
	void aRefreshKeepsWhatIsBeingEdited() throws IOException {
		openGallery();
		ScreenshotEntryWidget edited = gallery.getEntries().get(0);
		ScreenshotEntryWidget unchanged = gallery.getEntries().get(1);
		ScreenshotEntryWidget outdated = gallery.getEntries().get(2);
		type(name(edited), "edited.png");
		writePng(screenshotsDir.resolve("a.png"), at(0));
		screenshot("d.png", at('d'));

		refresh();

		assertEquals(List.of("d.png", "edited.png", "b.png", "a.png"), names());
		assertSame(edited, gallery.getEntries().get(1));
		assertSame(unchanged, gallery.getEntries().get(2));
		assertNotSame(outdated, gallery.getEntries().get(3), "its metadata changed on the disk");

		Files.delete(screenshotsDir.resolve("b.png"));
		refresh();
		assertEquals(List.of("d.png", "edited.png", "a.png"), names());
	}

	@Test
	void anEntryGoesBackToItsPlaceWhenItsDeletionFails() {
		openGallery();
		int before = changes;
		Screenshot b = find("b.png");

		ScreenshotEntryWidget removed = gallery.removeEntry(b);
		assertEquals(List.of("c.png", "a.png"), names());
		assertNull(gallery.removeEntry(b), "already removed");

		gallery.restoreEntry(removed);
		gallery.restoreEntry(removed);
		assertEquals(List.of("c.png", "b.png", "a.png"), names());
		assertSame(removed, gallery.getEntries().get(1));
		assertEquals(before + 2, changes);
	}
}
