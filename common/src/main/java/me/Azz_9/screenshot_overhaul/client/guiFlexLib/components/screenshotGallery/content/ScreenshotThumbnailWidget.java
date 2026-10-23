package me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.screenshotGallery.content;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import me.Azz_9.flex_lib.client.gui.components.FlexTextureImg;
import me.Azz_9.flex_lib.client.gui.events.EventType;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.PseudoState;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.Transition;
import me.Azz_9.flex_lib.client.gui.style.properties.Cursor;
import me.Azz_9.flex_lib.client.gui.style.properties.ObjectFit;
import me.Azz_9.flex_lib.client.gui.style.properties.Overflow;
import me.Azz_9.flex_lib.client.gui.style.properties.Transform;
import me.Azz_9.screenshot_overhaul.client.guiFlexLib.components.gallery.AbstractThumbnailWidget;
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

		FlexTextureImg innerImage = new FlexTextureImg(screenshot.file(), MAX_THUMBNAIL_IMAGE_WIDTH, FlexTextureImg.LoadingSpinner.SPINNING_SQUARES, false);
		innerImage.declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.HEIGHT, Length.percent(100))
				.set(StyleProperties.OBJECT_FIT, ObjectFit.COVER)
				.transition(new Transition<>(StyleProperties.TRANSFORM, 200));
		innerImage.declaredStyle().on(PseudoState.HOVER)
				.set(StyleProperties.TRANSFORM, Transform.builder().scale(1.04f).build());

		events().addEventListener(EventType.MOUSE_CLICK, event -> System.out.println(innerImage.borderBox().height()));

		add(innerImage);
	}

	@Override
	public void showRightClickMenu(double mouseX, double mouseY) {
		// TODO
	}
}
