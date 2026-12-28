package me.Azz_9.screenshot_overhaul.client.gui.components.recycleBin.content;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractGalleryEntryWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.content.PanoramaThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.content.ScreenshotThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinItem;
import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.button.FlexButton;
import me.azz_9.flex_lib.client.config.gui.Clicks;
import me.azz_9.flex_lib.client.style.Sides;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.*;

/**
 * A deleted screenshot or panorama: its preview, its name, and the buttons to restore it or to delete it for good. A
 * right click on the preview opens a menu with the same actions. Nothing is edited here.
 */
public class RecycleBinEntryWidget extends AbstractGalleryEntryWidget {

	private static final int NAME_HEIGHT = 20;
	private static final int NAME_PADDING = 4;

	private final @NotNull RecycleBinItem item;
	private final @NotNull AbstractThumbnailWidget thumbnailWidget;
	private final @NotNull Consumer<RecycleBinItem> onRestoreRequested;
	private final @NotNull Consumer<RecycleBinItem> onDeleteRequested;

	public RecycleBinEntryWidget(
			final float aspectRatio,
			final @NotNull RecycleBinItem item,
			final @NotNull Consumer<RecycleBinItem> onRestoreRequested,
			final @NotNull Consumer<RecycleBinItem> onDeleteRequested
	) {
		super(item.stored().directory());
		this.item = item;
		this.onRestoreRequested = onRestoreRequested;
		this.onDeleteRequested = onDeleteRequested;

		thumbnailWidget = createThumbnail(aspectRatio);

		Div buttons = new Div();
		buttons.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX);
		buttons.addAll(
				createButton("screenshot_overhaul.recycle_bin.restore", null, onRestoreRequested),
				createButton("screenshot_overhaul.delete", "screenshot_overhaul.recycle_bin.delete_permanently", onDeleteRequested)
		);

		addAll(thumbnailWidget, createName(), buttons);
	}

	/** The 3D preview of a panorama that has its six faces, else the first image. */
	private @NotNull AbstractThumbnailWidget createThumbnail(final float aspectRatio) {
		if (item.panorama() == null) {
			return new ScreenshotThumbnailWidget(aspectRatio, item.images().getFirst(), null, _ -> onDeleteRequested.accept(item)) {
				@Override
				public void showRightClickMenu(final double mouseX, final double mouseY) {
					openMenu(mouseX, mouseY);
				}
			};
		}

		PanoramaThumbnailWidget thumbnail = new PanoramaThumbnailWidget(item.panorama(), null, _ -> onDeleteRequested.accept(item)) {
			@Override
			public void showRightClickMenu(final double mouseX, final double mouseY) {
				openMenu(mouseX, mouseY);
			}
		};
		// aligned with the screenshots around it
		thumbnail.declaredStyle().set(StyleProperties.ASPECT_RATIO, aspectRatio);
		return thumbnail;
	}

	private @NotNull Div createName() {
		Div name = new Div();
		name.addTextLiteral(item.name());
		name.setTooltip(Component.literal(item.originalPath()));
		name.declaredStyle()
				.set(StyleProperties.HEIGHT, Length.px(NAME_HEIGHT))
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.PADDING, Sides.of(Length.zero(), Length.px(NAME_PADDING)))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER)
				.set(StyleProperties.WHITE_SPACE, WhiteSpace.NOWRAP)
				.set(StyleProperties.OVERFLOW_X, Overflow.AUTO_CONTENT_MINECRAFT_SCROLL);
		return name;
	}

	private @NotNull FlexButton createButton(final @NotNull String translationKey, final @Nullable String tooltipKey, final @NotNull Consumer<RecycleBinItem> action) {
		FlexButton button = new FlexButton();
		button.addText(translationKey);
		button.setTooltip(tooltipKey);
		Clicks.onPress(button, () -> action.accept(item));
		button.declaredStyle()
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.FLEX_BASIS, Length.zero())
				.set(StyleProperties.MIN_WIDTH, Length.zero());
		return button;
	}

	private void openMenu(final double x, final double y) {
		RightClickMenu.open(root(), (float) x, (float) y, List.of(
				new RightClickMenu.Item(
						CommonSprites.RESET_SPRITE,
						"screenshot_overhaul.recycle_bin.restore",
						() -> onRestoreRequested.accept(item)
				),
				new RightClickMenu.Item(
						CommonSprites.DELETE_SPRITE,
						"screenshot_overhaul.recycle_bin.delete_permanently",
						() -> onDeleteRequested.accept(item)
				)
		));
	}

	public @NotNull RecycleBinItem getItem() {
		return item;
	}

	@Override
	public void triggerLoad() {
		thumbnailWidget.load();
	}

	@Override
	public @NotNull String getName() {
		return item.name();
	}

	@Override
	public @NotNull String getPathRelativeToScreenshotDir() {
		return item.originalPath();
	}

	/** In the recycle bin, the date is the one of the deletion. */
	@Override
	public long getTimestampOrLastModified() {
		return item.deletedAt();
	}

	private @NotNull Metadata metadata() {
		return item.images().getFirst().getMetadata();
	}

	@Override
	public @Nullable String getWorldName() {
		return metadata().getWorldName();
	}

	@Override
	public @Nullable String getServerIp() {
		return metadata().getServerIp();
	}

	// nothing to save

	@Override
	protected boolean hasNameChanged() {
		return false;
	}

	@Override
	public boolean hasChanged() {
		return false;
	}

	@Override
	public boolean isValid() {
		return true;
	}

	@Override
	public void commitChanges() {
	}

	@Override
	public void revertChanges() {
	}
}
