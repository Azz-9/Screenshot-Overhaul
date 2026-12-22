package me.Azz_9.screenshot_overhaul.client.gui.components.screenshotGallery;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.utils.StringUtils.pretty;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

import me.Azz_9.flex_lib.client.cache.LRUFlexTextureCache;
import me.Azz_9.flex_lib.client.gui.components.Div;
import me.Azz_9.flex_lib.client.gui.components.FlexText;
import me.Azz_9.flex_lib.client.gui.components.button.FlexButton;
import me.Azz_9.flex_lib.client.gui.components.button.FlexIconButton;
import me.Azz_9.flex_lib.client.gui.components.img.FlexTextureImg;
import me.Azz_9.flex_lib.client.gui.components.img.ImgAppearance;
import me.Azz_9.flex_lib.client.gui.components.img.LoadingSpinner;
import me.Azz_9.flex_lib.client.gui.events.mouse.mouseButton.MouseDownEvent;
import me.Azz_9.flex_lib.client.gui.renderer.Ease;
import me.Azz_9.flex_lib.client.gui.renderer.Easing;
import me.Azz_9.flex_lib.client.gui.style.Length;
import me.Azz_9.flex_lib.client.gui.style.Sides;
import me.Azz_9.flex_lib.client.gui.style.StyleProperties;
import me.Azz_9.flex_lib.client.gui.style.Transition;
import me.Azz_9.flex_lib.client.gui.style.properties.*;
import me.Azz_9.screenshot_overhaul.client.Colors;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

/**
 * Overlay showing a single screenshot over the whole screen, with navigation to its neighbours, the copy, delete and
 * "edit metadata" actions and the {@link MetadataEditorPanel}.
 * <p>
 * The overlay is meant to be added to the root of the screen, after everything else: it covers the screen and, being
 * the topmost element under the pointer, takes every mouse event, so nothing under it is hovered or clicked.
 * <p>
 * Escape is not handled here: the screen consumes it before any element sees it, see {@link #handleEscape()}.
 */
public class FullViewWidget extends Div {

	// layout
	private static final int CLOSE_BUTTON_MARGIN = 15;
	private static final int IMAGE_ROW_PADDING = 20;
	private static final int NAV_BUTTON_SIZE = 20;
	/** The image keeps clear of the screen edges and of the navigation buttons. */
	private static final int PAGE_SIDE_PADDING = IMAGE_ROW_PADDING + NAV_BUTTON_SIZE;
	private static final int TEXT_LINE_HEIGHT = 10;
	private static final int ACTION_BUTTON_WIDTH = 80;
	private static final int ACTION_BUTTON_GAP = 10;
	private static final int ACTION_BUTTON_MARGIN_BOTTOM = 10;
	private static final int METADATA_PANEL_WIDTH = 200;
	/** The two text lines under the image: the path, then the metadata summary. */
	private static final int PAGE_TEXT_HEIGHT = TEXT_LINE_HEIGHT * 2 + 4;

	// transition between two screenshots
	private static final long SLIDE_DURATION_MS = 150;
	/** Where the page of the current screenshot is, as opposed to {@link #offscreen}. */
	private static final Transform IN_PLACE = Transform.builder().translateX(Length.zero()).build();
	/** The ease of the slide before the port to Flex Lib. */
	private static final Easing SLIDE_EASING = Ease.OUT_QUAD;

	/** Largest side of the displayed texture; the preloaded neighbours use the same size, so they share the image's cache entry. */
	public static final int MAX_TEXTURE_SIDE_SIZE = 1920;
	private static final long COPY_RESET_DELAY_MS = 5000;

	// children
	/** The page that shows the current screenshot. */
	private @NotNull Page front;
	/** The page waiting off screen: it becomes the front when the user navigates. */
	private @NotNull Page back;
	private final @NotNull FlexIconButton backButton;
	private final @NotNull FlexIconButton nextButton;
	private final @NotNull FlexText copyText;
	private final @NotNull MetadataEditorPanel metadataPanel;

	private @NotNull Screenshot currentScreenshot;
	/** The time until which a slide is running; navigation is ignored meanwhile, as before the port. */
	private long slideEndsAt = 0;
	/** Bumped by each copy, so that the label reset of an older copy does not cut the label of a newer one. */
	private int copyGeneration = 0;

	private final @NotNull Consumer<Screenshot> onScreenshotChanged;
	private final @NotNull Consumer<Screenshot> onDeleteRequested;
	private final @NotNull Runnable onClose;
	private final @NotNull Runnable onDropFocus;
	private final @NotNull Function<Screenshot, Optional<Screenshot>> nextSupplier;
	private final @NotNull Function<Screenshot, Optional<Screenshot>> prevSupplier;

	/**
	 * @param screenshot          the screenshot to show first; its file must exist
	 * @param onScreenshotChanged called when the user navigates to another screenshot
	 * @param onDeleteRequested   called when the user presses the delete button
	 * @param onClose             called when the user presses the close button
	 * @param onDropFocus         asks the screen to drop the keyboard focus: called when the metadata panel closes or its
	 *                            fields are rebuilt, so that no keystroke goes to a field that is hidden or gone
	 * @param nextSupplier        gives the screenshot after the given one, or null at the end
	 * @param prevSupplier        gives the screenshot before the given one, or null at the start
	 */
	public FullViewWidget(
			final @NotNull Screenshot screenshot,
			final @NotNull Consumer<Screenshot> onScreenshotChanged,
			final @NotNull Consumer<Screenshot> onDeleteRequested,
			final @NotNull Runnable onClose,
			final @NotNull Runnable onDropFocus,
			final @NotNull Function<Screenshot, Optional<Screenshot>> nextSupplier,
			final @NotNull Function<Screenshot, Optional<Screenshot>> prevSupplier
	) {
		this.currentScreenshot = screenshot;
		this.onScreenshotChanged = onScreenshotChanged;
		this.onDeleteRequested = onDeleteRequested;
		this.onClose = onClose;
		this.onDropFocus = onDropFocus;
		this.nextSupplier = nextSupplier;
		this.prevSupplier = prevSupplier;

		declaredStyle()
				.set(StyleProperties.POSITION, Position.FIXED)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.RIGHT, Length.zero())
				.set(StyleProperties.BOTTOM, Length.zero())
				.set(StyleProperties.LEFT, Length.zero())
				.set(StyleProperties.Z_INDEX, 1000)
				.set(StyleProperties.BACKGROUND_COLOR, Colors.BLACK_TRANSPARENT)
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
				// keeps the closed metadata panel, which waits off screen, from showing or being hit
				.set(StyleProperties.OVERFLOW, Overflow.HIDDEN);

		// created first: the buttons below toggle it. It is added last, to be painted over, and hit before, the rest.
		metadataPanel = new MetadataEditorPanel(METADATA_PANEL_WIDTH, this::refreshInfo, onDropFocus);

		// top row: close button
		FlexIconButton closeButton = FlexIconButton.basic20x20(CommonSprites.ARROW_BACK_SPRITE);
		closeButton.tooltip("screenshot_overhaul.close");
		closeButton.events().addEventListener(MouseDownEvent.class, _ -> onClose.run());

		Div topRow = new Div();
		topRow.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.PADDING, Sides.of(
						Length.px(CLOSE_BUTTON_MARGIN), Length.zero(), Length.px(5), Length.px(CLOSE_BUTTON_MARGIN)));
		topRow.add(closeButton);

		// middle: the pages, with the navigation buttons over them
		backButton = FlexIconButton.basic20x20(CommonSprites.ARROW_LEFT_SPRITE);
		backButton.tooltip("screenshot_overhaul.navigation.back");
		backButton.events().addEventListener(MouseDownEvent.class, _ -> navigatePrevious());

		nextButton = FlexIconButton.basic20x20(CommonSprites.ARROW_RIGHT_SPRITE);
		nextButton.tooltip("screenshot_overhaul.navigation.next");
		nextButton.events().addEventListener(MouseDownEvent.class, _ -> navigateNext());

		// the screenshot, its path and its summary form a page; two pages slide when the user navigates
		front = new Page(screenshot, IN_PLACE);
		back = new Page(screenshot, offscreen(+1));

		// the pages cover the whole width, so that a slide goes from one edge of the screen to the other (this overlay
		// clips them); the buttons are over them, in the order of the tree, and do not move
		Div middle = new Div();
		middle.declaredStyle()
				.set(StyleProperties.POSITION, Position.RELATIVE)
				.set(StyleProperties.FLEX_GROW, 1f)
				.set(StyleProperties.MIN_HEIGHT, Length.zero());
		middle.addAll(front.element, back.element, navigationSlot(backButton, true), navigationSlot(nextButton, false));

		// bottom row: actions
		FlexButton deleteButton = new FlexButton();
		deleteButton.addText("screenshot_overhaul.delete");
		deleteButton.events().addEventListener(MouseDownEvent.class, _ -> onDeleteRequested.accept(currentScreenshot));

		FlexButton copyButton = new FlexButton();
		copyText = copyButton.addText("screenshot_overhaul.copy");
		copyButton.events().addEventListener(MouseDownEvent.class, _ -> copyCurrentScreenshot());

		FlexButton editMetadataButton = new FlexButton();
		editMetadataButton.addText("screenshot_overhaul.edit_metadata");
		editMetadataButton.events().addEventListener(MouseDownEvent.class, _ -> setMetadataPanelOpen(!metadataPanel.isOpen()));

		for (FlexButton actionButton : new FlexButton[]{deleteButton, copyButton, editMetadataButton}) {
			actionButton.declaredStyle().set(StyleProperties.WIDTH, Length.px(ACTION_BUTTON_WIDTH));
		}

		Div bottomRow = new Div();
		bottomRow.declaredStyle()
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.JUSTIFY_CONTENT, JustifyContent.CENTER)
				.set(StyleProperties.GAP, Length.px(ACTION_BUTTON_GAP))
				.set(StyleProperties.PADDING, Sides.of(
						Length.px(6), Length.zero(), Length.px(ACTION_BUTTON_MARGIN_BOTTOM), Length.zero()));
		bottomRow.addAll(deleteButton, copyButton, editMetadataButton);

		// before the panel joins this overlay: init() clears the field list, which flags the layout of the whole chain of
		// ancestors as dirty, and an overlay born dirty never flags the root once attached, so it would not be laid out
		metadataPanel.init(screenshot);

		addAll(topRow, middle, bottomRow, metadataPanel);

		refreshNavButtons();
		preloadNeighbours(screenshot);
	}

	/** Puts a navigation button on one side of the middle, centered on the image and not on the texts under it. */
	private static @NotNull Div navigationSlot(final @NotNull FlexIconButton button, final boolean left) {
		Div slot = new Div();
		slot.declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.TOP, Length.zero())
				.set(StyleProperties.BOTTOM, Length.px(PAGE_TEXT_HEIGHT))
				.set(left ? StyleProperties.LEFT : StyleProperties.RIGHT, Length.px(IMAGE_ROW_PADDING))
				.set(StyleProperties.WIDTH, Length.px(NAV_BUTTON_SIZE))
				.set(StyleProperties.DISPLAY, Display.FLEX)
				.set(StyleProperties.ALIGN_ITEMS, AlignItems.CENTER);
		slot.add(button);
		return slot;
	}

	private static @NotNull Div createTextRow() {
		Div row = new Div();
		row.declaredStyle()
				.set(StyleProperties.HEIGHT, Length.px(TEXT_LINE_HEIGHT))
				.set(StyleProperties.TEXT_ALIGN, TextAlign.CENTER);
		return row;
	}

	// screenshot selection

	public @NotNull Screenshot getCurrentScreenshot() {
		return currentScreenshot;
	}

	/**
	 * Shows {@code screenshot} in place of the current one, at once and without notifying {@code onScreenshotChanged}.
	 * Used when the current screenshot is gone (deleted) and the screen picks the next one itself. A slide that is
	 * running is cancelled.
	 * The file of {@code screenshot} must exist.
	 */
	public void show(final @NotNull Screenshot screenshot) {
		currentScreenshot = screenshot;
		// the fields of the previous screenshot are about to go: a focused one would keep the keystrokes
		onDropFocus.run();
		front.show(screenshot);
		front.jumpTo(IN_PLACE);
		back.jumpTo(offscreen(+1));
		slideEndsAt = 0;
		metadataPanel.init(screenshot);
		refreshNavButtons();
		preloadNeighbours(screenshot);
	}

	/**
	 * Slides to {@code screenshot}: the current one leaves on the side it came from, the new one comes from the other
	 * side.
	 *
	 * @param direction +1 to go forward (the new screenshot comes from the right), -1 to go back
	 */
	private void slideTo(final @NotNull Screenshot screenshot, final int direction) {
		currentScreenshot = screenshot;
		onDropFocus.run();

		// the new page starts on its side without moving there: a transition only runs for a value that changes
		Page incoming = back;
		incoming.show(screenshot);
		incoming.jumpTo(offscreen(direction));
		incoming.moveTo(IN_PLACE);
		front.moveTo(offscreen(-direction));
		back = front;
		front = incoming;
		slideEndsAt = System.currentTimeMillis() + SLIDE_DURATION_MS;

		metadataPanel.init(screenshot);
		refreshNavButtons();
		preloadNeighbours(screenshot);
	}

	private static @NotNull Transform offscreen(final int direction) {
		return Transform.builder().translateX(Length.percent(100f * direction)).build();
	}

	private boolean isSliding() {
		return System.currentTimeMillis() < slideEndsAt;
	}

	private void navigateNext() {
		if (isSliding()) return;
		Optional<Screenshot> next = nextSupplier.apply(currentScreenshot);
		if (next.isPresent() && next.get().file().exists()) {
			slideTo(next.get(), +1);
			onScreenshotChanged.accept(next.get());
		}
	}

	private void navigatePrevious() {
		if (isSliding()) return;
		Optional<Screenshot> prev = prevSupplier.apply(currentScreenshot);
		if (prev.isPresent() && prev.get().file().exists()) {
			slideTo(prev.get(), -1);
			onScreenshotChanged.accept(prev.get());
		}
	}

	/** Enables the navigation buttons that have a screenshot to go to. */
	public void refreshNavButtons() {
		backButton.setDisabled(prevSupplier.apply(currentScreenshot).isEmpty());
		nextButton.setDisabled(nextSupplier.apply(currentScreenshot).isEmpty());
	}

	private void preloadNeighbours(final @NotNull Screenshot screenshot) {
		Optional<Screenshot> next = nextSupplier.apply(screenshot);
		Optional<Screenshot> prev = prevSupplier.apply(screenshot);
		next.ifPresent(value -> LRUFlexTextureCache.get(value.file().toPath(), MAX_TEXTURE_SIDE_SIZE));
		prev.ifPresent(value -> LRUFlexTextureCache.get(value.file().toPath(), MAX_TEXTURE_SIDE_SIZE));
	}

	// info line

	/** Rewrites the metadata summary of the current screenshot, after its metadata was edited. */
	public void refreshInfo() {
		front.refreshInfo(currentScreenshot);
	}

	private static @NotNull String buildInfoLine(final @NotNull Screenshot screenshot) {
		StringBuilder line = new StringBuilder();
		Metadata meta = screenshot.getMetadata();
		if (meta.getX() != null && meta.getY() != null && meta.getZ() != null)
			line.append("X: ").append(meta.getX())
					.append(" Y: ").append(meta.getY())
					.append(" Z: ").append(meta.getZ());
		if (meta.getWorldName() != null) {
			if (!line.isEmpty()) line.append(" • ");
			line.append(meta.getWorldName());
		}
		if (meta.getDimension() != null) {
			if (!line.isEmpty()) line.append(" • ");
			line.append(pretty(meta.getDimension().getPath()));
		}
		if (meta.getBiome() != null) {
			if (!line.isEmpty()) line.append(" • ");
			line.append(pretty(meta.getBiome().getPath()));
		}
		return line.toString();
	}

	// copy

	private void copyCurrentScreenshot() {
		int generation = ++copyGeneration;
		copyText.textTranslatable("screenshot_overhaul.copying");

		// the copy runs off the render thread: the tree is only touched back on it
		CopyScreenshot.copyToClipboardWithToastError(
				currentScreenshot.file(),
				() -> MINECRAFT.execute(() -> {
					if (generation != copyGeneration) return;
					copyText.textTranslatable("screenshot_overhaul.copied");
					CompletableFuture.delayedExecutor(COPY_RESET_DELAY_MS, TimeUnit.MILLISECONDS).execute(() ->
							MINECRAFT.execute(() -> {
								if (generation == copyGeneration) copyText.textTranslatable("screenshot_overhaul.copy");
							}));
				}),
				() -> MINECRAFT.execute(() -> {
					if (generation == copyGeneration) copyText.textTranslatable("screenshot_overhaul.copy");
				})
		);
	}

	// escape

	/**
	 * What Escape does in the full view: closes the metadata panel if it is open, otherwise the full view.
	 * The screen calls it, since Escape never reaches the elements.
	 */
	public void handleEscape() {
		if (metadataPanel.isOpen()) {
			setMetadataPanelOpen(false);
		} else {
			onClose.run();
		}
	}

	private void setMetadataPanelOpen(final boolean open) {
		metadataPanel.setOpen(open);
		if (!open) onDropFocus.run();
	}

	// page

	/**
	 * A screenshot with its path and its summary, covering the middle of the overlay. It moves with a transition of its transform;
	 * {@link #jumpTo} places it without one.
	 */
	private static final class Page {

		private final @NotNull Div element = new Div();
		private final @NotNull FlexTextureImg image;
		private final @NotNull FlexText pathText;
		private final @NotNull FlexText infoText;

		private Page(final @NotNull Screenshot screenshot, final @NotNull Transform initial) {
			image = new FlexTextureImg(
					screenshot.file(),
					MAX_TEXTURE_SIDE_SIZE,
					LoadingSpinner.SPINNING_SQUARES,
					ImgAppearance.FADE_IN_UNLESS_CACHED,
					false
			);
			image.declaredStyle()
					.set(StyleProperties.FLEX_GROW, 1f)
					.set(StyleProperties.MIN_HEIGHT, Length.zero())
					.set(StyleProperties.MIN_WIDTH, Length.zero())
					.set(StyleProperties.OBJECT_FIT, ObjectFit.CONTAIN);

			Div pathRow = createTextRow();
			pathText = pathRow.addTextLiteral(screenshot.pathRelativeToScreenshotDir());
			pathRow.declaredStyle().set(StyleProperties.MARGIN_TOP, Length.px(4));

			Div infoRow = createTextRow();
			infoText = infoRow.addTextLiteral(buildInfoLine(screenshot));

			element.declaredStyle()
					.set(StyleProperties.POSITION, Position.ABSOLUTE)
					.set(StyleProperties.TOP, Length.zero())
					.set(StyleProperties.RIGHT, Length.zero())
					.set(StyleProperties.BOTTOM, Length.zero())
					.set(StyleProperties.LEFT, Length.zero())
					.set(StyleProperties.DISPLAY, Display.FLEX)
					.set(StyleProperties.FLEX_DIRECTION, FlexDirection.COLUMN)
					.set(StyleProperties.PADDING, Sides.of(Length.zero(), Length.px(PAGE_SIDE_PADDING)))
					.set(StyleProperties.TRANSFORM, initial)
					.transition(slideTransition());
			element.addAll(image, pathRow, infoRow);
		}

		private static @NotNull Transition<Transform> slideTransition() {
			return new Transition<>(StyleProperties.TRANSFORM, SLIDE_DURATION_MS, SLIDE_EASING);
		}

		/** Shows {@code screenshot} in this page. */
		void show(final @NotNull Screenshot screenshot) {
			image.setTexturePath(screenshot.file().toPath());
			pathText.textLiteral(screenshot.pathRelativeToScreenshotDir());
			refreshInfo(screenshot);
		}

		void refreshInfo(final @NotNull Screenshot screenshot) {
			infoText.textLiteral(buildInfoLine(screenshot));
		}

		/** Slides to {@code transform}. */
		void moveTo(final @NotNull Transform transform) {
			element.declaredStyle().set(StyleProperties.TRANSFORM, transform);
		}

		/**
		 * Places the page at {@code transform} at once, and stops the slide that was running. A transition starts when a
		 * style is resolved with another value, so it is taken off while the new value is resolved here, then put back.
		 */
		void jumpTo(final @NotNull Transform transform) {
			element.declaredStyle().transition().set(StyleProperties.TRANSFORM, transform);
			element.computedStyle();
			element.declaredStyle().transition(slideTransition());
		}
	}
}
