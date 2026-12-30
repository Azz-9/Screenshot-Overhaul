package me.Azz_9.screenshot_overhaul.client.gui.components.gallery;

import static org.junit.jupiter.api.Assertions.*;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.testing.GuiTestSupport;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FlexNode;
import me.azz_9.flex_lib.client.component.FlexText;
import me.azz_9.flex_lib.client.style.length.Length;

/** The order, the search and the separators, with entries that only have what they need. */
class ScrollableGalleryTest extends GuiTestSupport {

	private static final String SEPARATOR = "screenshot_overhaul.gallery_widget.separator.";

	private static final class Entry extends AbstractGalleryEntryWidget {
		private final String path;
		private final long timestamp;
		private final @Nullable String world;
		private final @Nullable String server;

		private Entry(final String path, final int day, final int hour, final @Nullable String world, final @Nullable String server) {
			super(Path.of(""));
			this.path = path;
			this.timestamp = LocalDateTime.of(2026, 12, day, hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
			this.world = world;
			this.server = server;
		}

		@Override
		public String getName() {
			return Path.of(path).getFileName().toString();
		}

		@Override
		public String getPathRelativeToScreenshotDir() {
			return nativePath(path);
		}

		@Override
		public long getTimestampOrLastModified() {
			return timestamp;
		}

		@Override
		public @Nullable String getWorldName() {
			return world;
		}

		@Override
		public @Nullable String getServerIp() {
			return server;
		}

		@Override
		protected boolean hasNameChanged() {
			return false;
		}

		@Override
		public void triggerLoad() {
		}

		@Override
		public boolean hasChanged() {
			return false;
		}

		@Override
		public void commitChanges() {
		}

		@Override
		public void revertChanges() {
		}
	}

	private static final class Gallery extends ScrollableGallery<Entry> {
		private Gallery() {
			super(Config.screenshotSortOrder, Length.px(100), 1f, "empty");
		}
	}

	private Gallery gallery;
	private final Entry morning = new Entry("b/morning", 1, 8, "Alpha", null);
	private final Entry evening = new Entry("b/evening", 1, 20, "Beta", "example.org");
	private final Entry later = new Entry("Été", 2, 12, null, "example.com");
	private final Entry last = new Entry("a/last", 3, 12, "Alpha", null);

	@BeforeEach
	void createGallery() {
		gallery = show(new Gallery());
		gallery.batchUpdate(() -> {
			gallery.setEntries(List.of(evening, last, morning, later));
			gallery.sortEntries(SortMode.DATE_DESC);
		});
	}

	/** What the grid shows: the names, and the separators between brackets. */
	private List<String> shown() {
		List<String> shown = new ArrayList<>();
		for (FlexNode node : ((Div) gallery.child(1)).children()) {
			if (node instanceof Entry entry) {
				if (entry.isShownInGallery()) shown.add(entry.getName());
			} else {
				shown.add("[" + findAll(node, FlexText.class).getFirst() + "]");
			}
		}
		return shown;
	}

	/** The same without the text of the separators, which depends on the language for a date. */
	private List<String> shownByDay() {
		return shown().stream().map(text -> text.startsWith("[") ? "-" : text).toList();
	}

	// ---------------------------------------------------------------- order

	@Test
	void theDaysAreSeparated() {
		assertEquals(List.of("-", "last", "-", "Été", "-", "evening", "morning"), shownByDay());

		gallery.sortEntries(SortMode.DATE_ASC);
		assertEquals(List.of("-", "morning", "evening", "-", "Été", "-", "last"), shownByDay());
	}

	@Test
	void theWorldsAreSeparatedAndThoseWithoutAreLast() {
		gallery.sortEntries(SortMode.WORLD_NAME_ASC);
		assertEquals(List.of("[Alpha]", "last", "morning", "[Beta]", "evening", "[" + SEPARATOR + "no_world]", "Été"), shown());

		gallery.sortEntries(SortMode.WORLD_NAME_DESC);
		assertEquals(List.of("[Beta]", "evening", "[Alpha]", "last", "morning", "[" + SEPARATOR + "no_world]", "Été"), shown());
	}

	@Test
	void theServersAreSeparatedAndThoseWithoutAreLast() {
		gallery.sortEntries(SortMode.SERVER_IP_ASC);
		assertEquals(List.of("[example.com]", "Été", "[example.org]", "evening", "[" + SEPARATOR + "no_server]", "last", "morning"), shown());

		gallery.sortEntries(SortMode.SERVER_IP_DESC);
		assertEquals("[example.org]", shown().getFirst());
		assertEquals("morning", shown().getLast());
	}

	@Test
	void theNewestIsFirstInEachFolder() {
		gallery.sortEntries(SortMode.FOLDER_ASC);
		assertEquals(List.of("[a]", "last", "[b]", "evening", "morning", "[" + SEPARATOR + "no_folder]", "Été"), shown());

		gallery.sortEntries(SortMode.FOLDER_DESC);
		assertEquals(List.of("[b]", "evening", "morning", "[a]", "last", "[" + SEPARATOR + "no_folder]", "Été"), shown());
	}

	@Test
	void theOrderIsRemembered() {
		assertEquals(SortMode.DATE_DESC, gallery.getSortButton().value());

		gallery.getSortButton().cycle(1);

		assertEquals(SortMode.DATE_ASC, Config.screenshotSortOrder.value());
		assertEquals("morning", shownByDay().get(1));
		assertEquals(SortMode.DATE_ASC, new Gallery().getSortButton().value());
	}

	// ---------------------------------------------------------------- search and filter

	@Test
	void theSearchIgnoresTheCaseAndTheSpacesAround() {
		type(gallery.getSearchBar(), " LAST ");
		assertEquals(List.of("-", "last"), shownByDay());

		type(gallery.getSearchBar(), "nothing");
		assertEquals(List.of(), shown(), "no separator without entry");

		type(gallery.getSearchBar(), "");
		assertEquals(7, shown().size());
	}

	@Test
	void theSearchKeepsTheAccents() {
		type(gallery.getSearchBar(), "été");
		assertEquals(List.of("-", "Été"), shownByDay());

		type(gallery.getSearchBar(), "ete");
		assertEquals(List.of(), shown());
	}

	@Test
	void onlyTheFavoritesAreShown() {
		ScreenshotLibrary.states().setFavorite(nativePath("b/evening"), true);
		ScreenshotLibrary.states().setFavorite("Été", true);

		gallery.getFilterButton().cycle(1);
		assertEquals(List.of("-", "Été", "-", "evening"), shownByDay());

		type(gallery.getSearchBar(), "eve");
		assertEquals(List.of("-", "evening"), shownByDay());
	}

	// ---------------------------------------------------------------- updates

	@Test
	void aBatchIsShownAtItsEnd() {
		List<String> before = shown();

		gallery.batchUpdate(() -> {
			gallery.batchUpdate(() -> gallery.removeEntry(last));
			gallery.addEntry(last);
			gallery.removeEntry(evening);
			assertEquals(before, shown());
		});
		assertEquals(List.of("-", "Été", "-", "morning", "-", "last"), shownByDay());

		assertThrows(IllegalStateException.class, () -> gallery.batchUpdate(() -> {
			gallery.removeEntry(last);
			throw new IllegalStateException();
		}));
		assertEquals(List.of("-", "Été", "-", "morning"), shownByDay(), "even after a failure");
	}
}
