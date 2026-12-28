package me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery.content;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import me.azz_9.flex_lib.client.component.FlexClickableDiv;
import me.azz_9.flex_lib.client.component.FocusPolicy;
import me.azz_9.flex_lib.client.component.image.FlexTextureImg;
import me.azz_9.flex_lib.client.component.image.ImgAppearance;
import me.azz_9.flex_lib.client.component.image.LoadingSpinner;
import me.azz_9.flex_lib.client.event.mouse.MouseClickEvent;
import me.azz_9.flex_lib.client.event.mouse.MouseDownEvent;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.Cursor;
import me.azz_9.flex_lib.client.style.property.ObjectFit;
import me.azz_9.flex_lib.client.style.property.Overflow;
import me.azz_9.flex_lib.client.style.property.Transform;
import me.azz_9.flex_lib.client.style.PseudoState;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.azz_9.flex_lib.client.style.Transition;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

public class ScreenshotThumbnailWidget extends AbstractThumbnailWidget {

	public static final int MAX_THUMBNAIL_IMAGE_WIDTH = 512;

	private final @NotNull FlexTextureImg innerImage;

	private final @NotNull Screenshot screenshot;
	private final @Nullable Consumer<Screenshot> onClick;
	private final @NotNull Consumer<Screenshot> onDeleteRequested;

	/** @param onClick what a left click does, or null: the thumbnail then does not look clickable */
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
				.set(StyleProperties.OVERFLOW, Overflow.HIDDEN);

		this.innerImage = FlexTextureImg.builder(screenshot.file().toPath(), MAX_THUMBNAIL_IMAGE_WIDTH)
				.spinner(LoadingSpinner.SPINNING_SQUARES)
				.appearance(ImgAppearance.FADE_IN)
				.lazyLoading()
				.build();
		this.innerImage.setFadeDuration(200);
		this.innerImage.setLazyLoadingMargin(200);
		this.innerImage.declaredStyle()
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_SEMI_TRANSPARENT)
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.HEIGHT, Length.percent(100))
				.set(StyleProperties.OBJECT_FIT, ObjectFit.COVER)
				.set(StyleProperties.POINTER_EVENTS, false);

		if (onClick != null) {
			declaredStyle().set(StyleProperties.CURSOR, Cursor.POINTER);
			this.innerImage.declaredStyle()
					.transition(new Transition<>(StyleProperties.TRANSFORM, 200));
			this.innerImage.declaredStyle().parentOn(PseudoState.HOVER)
					.set(StyleProperties.TRANSFORM, Transform.builder().scale(1.04f).build());
		} else {
			setFocusPolicy(FocusPolicy.NONE);
		}

		// when FlexClickableDiv plays its sound: a press of the mouse, or a click of the keyboard. The events of the
		// children (favorite button) bubble up to here, hence the target checks
		events().addEventListener(MouseDownEvent.class, event -> {
			if (event.target() != this) return;
			if (event.leftClick()) open();
			else if (event.rightClick()) showRightClickMenu(event.mouseX(), event.mouseY());
		});
		events().addEventListener(MouseClickEvent.class, event -> {
			if (event.target() == this && event.fromKeyboard()) open();
		});

		add(innerImage);
	}

	private void open() {
		if (onClick != null) onClick.accept(screenshot);
	}

	/** The click sound of {@link FlexClickableDiv}, only when a click does something. */
	@Override
	protected void activate() {
		if (onClick != null) super.activate();
	}

	@Override
	public void load() {
		this.innerImage.load();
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
