package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import me.Azz_9.flex_lib.client.gui.components.img.FlexTextureImg;
import me.Azz_9.flex_lib.client.gui.components.img.ImgAppearance;
import me.Azz_9.flex_lib.client.gui.components.img.LoadingSpinner;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseButtonEvent;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.PseudoState;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.Transition;
import me.Azz_9.flex_lib.client.gui.style.properties.Cursor;
import me.Azz_9.flex_lib.client.gui.style.properties.ObjectFit;
import me.Azz_9.flex_lib.client.gui.style.properties.Overflow;
import me.Azz_9.flex_lib.client.gui.style.properties.Transform;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.AbstractThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

public class ScreenshotThumbnailWidget extends AbstractThumbnailWidget {

	public static final int MAX_THUMBNAIL_IMAGE_WIDTH = 512;

	private final @NotNull Screenshot screenshot;
	private final @Nullable Consumer<Screenshot> onClick;
	private final @NotNull Consumer<Screenshot> onDeleteRequested;

	public ScreenshotThumbnailWidget(
			final float aspectRatio,
			final @NotNull Screenshot screenshot,
			final @Nullable Consumer<Screenshot> onClick,
			final @NotNull Consumer<Screenshot> onDeleteRequested
	) {
		this.screenshot = screenshot;
		this.onClick = onClick;
		this.onDeleteRequested = onDeleteRequested;

		declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.ASPECT_RATIO, aspectRatio)
				.set(StyleProperties.OVERFLOW, Overflow.HIDDEN)
				.set(StyleProperties.CURSOR, Cursor.POINTER);

		FlexTextureImg innerImage = new FlexTextureImg(
				screenshot.file(),
				MAX_THUMBNAIL_IMAGE_WIDTH,
				LoadingSpinner.SPINNING_SQUARES,
				ImgAppearance.FADE_IN,
				true
		);
		innerImage.setFadeDuration(200);
		innerImage.declaredStyle()
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_SEMI_TRANSPARENT)
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.HEIGHT, Length.percent(100))
				.set(StyleProperties.OBJECT_FIT, ObjectFit.COVER)
				.set(StyleProperties.POINTER_EVENTS, false)
				.transition(new Transition<>(StyleProperties.TRANSFORM, 200));
		innerImage.declaredStyle().parentOn(PseudoState.HOVER)
				.set(StyleProperties.TRANSFORM, Transform.builder().scale(1.04f).build());

		events().addEventListener(EventType.MOUSE_DOWN, event -> {
			if (event.target() == this && event instanceof MouseButtonEvent mouse && mouse.rightClick()) {
				if (mouse.leftClick() && onClick != null) {
					onClick.accept(screenshot);
				} else if (mouse.rightClick()) {
					showRightClickMenu(mouse.mouseX(), mouse.mouseY());
				}
			}
		});

		add(innerImage);
	}

	@Override
	public void showRightClickMenu(double mouseX, double mouseY) {
		RightClickMenu.open(root(), (float) mouseX, (float) mouseY, List.of(
				new RightClickMenu.Item(
						CommonSprites.COPY_SPRITE,
						"screenshot_overhaul.copy",
						() -> CopyScreenshot.copyToClipboardWithToastError(screenshot.file(), null, null)
				),
				new RightClickMenu.Item(
						CommonSprites.DELETE_SPRITE,
						"screenshot_overhaul.delete",
						() -> onDeleteRequested.accept(screenshot)
				)
		));
	}
}
