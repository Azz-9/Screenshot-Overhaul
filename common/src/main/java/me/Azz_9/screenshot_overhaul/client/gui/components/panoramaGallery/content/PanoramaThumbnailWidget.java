package me.Azz_9.screenshot_overhaul.client.gui.components.panoramaGallery.content;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

import me.azz_9.flex_lib.client.component.Div;
import me.azz_9.flex_lib.client.component.FocusPolicy;
import me.azz_9.flex_lib.client.component.image.LoadingSpinner;
import me.azz_9.flex_lib.client.component.ScreenGeometry;
import me.azz_9.flex_lib.client.event.Event;
import me.azz_9.flex_lib.client.event.mouse.DragEvent;
import me.azz_9.flex_lib.client.event.mouse.MouseClickEvent;
import me.azz_9.flex_lib.client.event.mouse.MouseDownEvent;
import me.azz_9.flex_lib.client.geometry.Box;
import me.azz_9.flex_lib.client.style.PseudoState;
import me.azz_9.flex_lib.client.style.Transition;
import me.azz_9.flex_lib.client.style.length.Length;
import me.azz_9.flex_lib.client.style.property.BackgroundImage;
import me.azz_9.flex_lib.client.style.property.Cursor;
import me.azz_9.flex_lib.client.style.property.Position;
import me.azz_9.flex_lib.client.style.StyleProperties;
import me.Azz_9.screenshot_overhaul.client.cache.PanoramaTextureCache;
import me.Azz_9.screenshot_overhaul.client.CommonSprites;
import me.Azz_9.screenshot_overhaul.client.gui.components.gallery.AbstractThumbnailWidget;
import me.Azz_9.screenshot_overhaul.client.gui.components.rightClickMenu.RightClickMenu;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.renderState.PanoramaThumbnailRenderQueue;
import me.Azz_9.screenshot_overhaul.client.renderState.PanoramaThumbnailRenderState;
import me.Azz_9.screenshot_overhaul.client.texture.PanoramaCubeMap;
import me.Azz_9.screenshot_overhaul.client.texture.PanoramaTexture;

/**
 * A 3D preview of a panorama: dragging it turns the view, clicking it uses the panorama.
 */
public class PanoramaThumbnailWidget extends AbstractThumbnailWidget {

	private static final float DRAG_SENSITIVITY = 0.45f;
	private static final float PITCH_CLAMP = 85f;
	private static final double DRAG_THRESHOLD = 4.0;
	/** The size of the texture, to keep its pixels sharp. */
	private static final int ICON_SIZE = 26;
	private static final int ICON_MARGIN = 2;

	private final @NotNull Panorama panorama;
	private final @Nullable Consumer<Panorama> onClick;
	private final @NotNull Consumer<Panorama> onDeleteRequested;

	private float yaw = 0f;
	private float pitch = 0f;

	// drag state of the current left press
	private boolean pressed = false;
	private boolean didDrag = false;
	private float pressX, pressY;
	private float lastX, lastY;

	/** @param onClick what a left click does, or null: the thumbnail can then only be dragged */
	public PanoramaThumbnailWidget(
			final @NotNull Panorama panorama,
			final @Nullable Consumer<Panorama> onClick,
			final @NotNull Consumer<Panorama> onDeleteRequested
	) {
		this.panorama = panorama;
		this.onClick = onClick;
		this.onDeleteRequested = onDeleteRequested;

		declaredStyle()
				.set(StyleProperties.WIDTH, Length.percent(100))
				.set(StyleProperties.ASPECT_RATIO, 1f)
				// the icon is placed in its corner
				.set(StyleProperties.POSITION, Position.RELATIVE)
				// tells that the view can be turned, clickable or not
				.set(StyleProperties.CURSOR, Cursor.MOVE);
		if (onClick == null) setFocusPolicy(FocusPolicy.NONE);

		add(createIcon());

		// the events of the children (favorite button) bubble up to here, hence the target checks
		events().addEventListener(MouseDownEvent.class, this::onMouseDown);
		events().addEventListener(DragEvent.class, this::onDrag);
		events().addEventListener(MouseClickEvent.class, this::onMouseClick);
	}

	/** The "360" icon in the bottom right corner; the pointer goes through it, to drag the view from there too. */
	private static @NotNull Div createIcon() {
		Div icon = new Div();
		icon.declaredStyle()
				.set(StyleProperties.POSITION, Position.ABSOLUTE)
				.set(StyleProperties.RIGHT, Length.px(ICON_MARGIN))
				.set(StyleProperties.BOTTOM, Length.px(ICON_MARGIN))
				.set(StyleProperties.WIDTH, Length.px(ICON_SIZE))
				.set(StyleProperties.HEIGHT, Length.px(ICON_SIZE))
				.set(StyleProperties.BACKGROUND_IMAGE, BackgroundImage.of(CommonSprites.PANORAMA_360_SPRITE))
				.set(StyleProperties.OPACITY, 0f)
				.set(StyleProperties.POINTER_EVENTS, false)
				.transition(new Transition<>(StyleProperties.OPACITY, 200));
		icon.declaredStyle().parentOn(PseudoState.HOVER)
				.set(StyleProperties.OPACITY, 0.5f);
		return icon;
	}

	// input

	private void onMouseDown(final @NotNull MouseDownEvent event) {
		if (event.target() != this) return;

		pressed = event.leftClick();
		didDrag = false;

		if (pressed) {
			pressX = lastX = event.mouseX();
			pressY = lastY = event.mouseY();
			// the drag goes on when the pointer leaves the thumbnail
			event.setPointerCapture();
		} else if (event.rightClick()) {
			showRightClickMenu(event.mouseX(), event.mouseY());
		}
	}

	private void onDrag(final @NotNull DragEvent event) {
		if (!pressed) return;

		if (Math.hypot(event.mouseX() - pressX, event.mouseY() - pressY) > DRAG_THRESHOLD) didDrag = true;

		if (didDrag) {
			yaw = Mth.wrapDegrees(yaw + (event.mouseX() - lastX) * DRAG_SENSITIVITY);
			pitch = Mth.clamp(pitch - (event.mouseY() - lastY) * DRAG_SENSITIVITY, -PITCH_CLAMP, PITCH_CLAMP);
		}
		lastX = event.mouseX();
		lastY = event.mouseY();
	}

	private void onMouseClick(final @NotNull MouseClickEvent event) {
		if (event.target() != this || !event.leftClick()) return;

		pressed = false;
		// Enter and Space are no drag, whatever the mouse did last
		if (didDrag && !event.fromKeyboard()) return;
		if (onClick == null) return;

		MINECRAFT.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		onClick.accept(panorama);
	}

	@Override
	public void defaultAction(final @NotNull Event event) {
		// not calling super: the click sound must not play on a press that starts a drag
	}

	@Override
	public void showRightClickMenu(double mouseX, double mouseY) {
		RightClickMenu.open(root(), (float) mouseX, (float) mouseY, List.of(new RightClickMenu.Item(
				CommonSprites.DELETE_SPRITE,
				"screenshot_overhaul.delete",
				() -> onDeleteRequested.accept(panorama)
		)));
	}

	// rendering

	@Override
	public void load() {
		PanoramaTextureCache.getThumbnail(panorama);
	}

	@Override
	public void render(final @NotNull GuiGraphicsExtractor graphics, final float opacity) {
		super.render(graphics, opacity);

		// scrolled out thumbnails are still rendered (only clipped): they must neither load nor be drawn offscreen,
		// else the texture cache would keep evicting the visible ones
		if (ScreenGeometry.visibleRectOnScreen(this, 0) == null) return;

		Box box = contentBox();
		int width = box.roundedWidth();
		int height = box.roundedHeight();
		if (width <= 0 || height <= 0) return;

		PanoramaTexture panoramaTexture = PanoramaTextureCache.getThumbnail(panorama);
		PanoramaCubeMap cubeMap = panoramaTexture.getCubeMap();
		if (!panoramaTexture.isReady() || cubeMap == null) {
			LoadingSpinner.SPINNING_SQUARES.render(graphics, box, opacity);
			return;
		}

		int x = box.roundedX();
		int y = box.roundedY();

		PanoramaThumbnailRenderQueue.enqueue(
				new PanoramaThumbnailRenderState(x, y, width, height, pitch, yaw, cubeMap)
		);

		if (cubeMap.getOffscreenTarget() != null && cubeMap.getOffscreenTarget().getColorTextureView() != null) {
			graphics.blit(
					cubeMap.getOffscreenTarget().getColorTextureView(),
					RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
					x, y,
					x + width, y + height,
					0f, 1f,
					1f, 0f
			);
		}
	}
}
