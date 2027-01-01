package me.azz_9.screenshot_overhaul.client.gui.components.recycleBin;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.screenshot_overhaul.client.gui.components.recycleBin.content.RecycleBinEntryWidget;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBin;
import me.azz_9.screenshot_overhaul.client.recycleBin.RecycleBinItem;
import me.azz_9.screenshot_overhaul.testing.GuiTestSupport;

class RecycleBinGalleryWidgetTest extends GuiTestSupport {

	private final List<RecycleBinItem> restored = new ArrayList<>();
	private final List<RecycleBinItem> deleted = new ArrayList<>();
	private RecycleBinGalleryWidget gallery;

	@BeforeEach
	void openGallery() {
		assertTrue(RecycleBin.recycle(screenshot("dir/a.png")));
		assertTrue(RecycleBin.recycle(screenshot("b.png")));
		gallery = show(new RecycleBinGalleryWidget(restored::add, deleted::add, () -> {
		}));
		assertEquals(List.of(), gallery.getItems());
		awaitTasks("the recycle bin", () -> !gallery.getItems().isEmpty());
	}

	private Set<String> names() {
		return gallery.getItems().stream().map(RecycleBinItem::name).collect(Collectors.toSet());
	}

	private FlexButton emptyButton() {
		return findAll(gallery.getTopBar(), FlexButton.class).stream()
				.filter(button -> button.children().stream().anyMatch(text -> text.toString().equals("screenshot_overhaul.recycle_bin.empty")))
				.findFirst().orElseThrow();
	}

	@Test
	void theDeletedItemsAreShown() {
		assertEquals(Set.of("a.png", "b.png"), names());
		for (RecycleBinEntryWidget entry : gallery.getEntries()) {
			assertEquals(entry.getItem().deletedAt(), entry.getTimestampOrLastModified());
			assertEquals(entry.getName().equals("a.png") ? "dir" : null, entry.getFolder());
			assertFalse(entry.hasChanged());
		}
	}

	@Test
	void theButtonsOfAnEntryAreForItsItem() {
		RecycleBinEntryWidget entry = gallery.getEntries().getFirst();
		List<FlexButton> buttons = findAll(entry, FlexButton.class);

		press(buttons.get(0));
		assertEquals(List.of(entry.getItem()), restored);
		assertEquals(List.of(), deleted);

		press(buttons.get(1));
		assertEquals(List.of(entry.getItem()), deleted);
	}

	@Test
	void anEntryComesBackWhenTheActionFails() {
		RecycleBinItem item = gallery.getItems().getFirst();

		RecycleBinEntryWidget entry = gallery.takeOut(item);
		assertEquals(1, gallery.getItems().size());
		assertNull(gallery.takeOut(item));

		gallery.putBack(entry);
		gallery.putBack(entry);
		assertEquals(2, gallery.getItems().size());
	}

	@Test
	void anEmptyBinCannotBeEmptied() {
		assertFalse(emptyButton().isDisabled());

		gallery.clear();
		assertTrue(emptyButton().isDisabled());

		gallery.reload();
		awaitTasks("the recycle bin", () -> !gallery.getItems().isEmpty());
		assertFalse(emptyButton().isDisabled());
	}
}
