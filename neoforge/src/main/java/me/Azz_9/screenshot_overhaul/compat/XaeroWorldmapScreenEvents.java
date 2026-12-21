package me.Azz_9.screenshot_overhaul.compat;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ScreenEvent;

import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

import me.Azz_9.screenshot_overhaul.compat.xaeroWorldmap.ScreenshotViewer;
import xaero.map.element.HoveredMapElementHolder;
import xaero.map.gui.GuiMap;
import xaero.map.gui.MapMouseButtonPress;
import xaero.map.misc.Misc;
import xaero.map.mods.SupportMods;

/**
 * NeoForge counterpart of Fabric's GuiMapMixin. Never apply a mixin to GuiMap on NeoForge: it recomputes the frames
 * of the whole modified class, and GuiMap is too big for ASM's limit, which crashes the game.
 * Private fields of GuiMap are read with reflection, so that the class is never transformed.
 */
public final class XaeroWorldmapScreenEvents {

	/** Same tolerance as Xaero's to tell a click from a drag of the map */
	private static final int CLICK_TOLERANCE = 5;

	private static final Map<GuiMap, ScreenshotViewer> VIEWERS = new WeakHashMap<>();

	private XaeroWorldmapScreenEvents() {
	}

	public static void register(IEventBus bus) {
		bus.addListener(ScreenEvent.Init.Post.class, event -> {
			if (event.getScreen() instanceof GuiMap guiMap)
				VIEWERS.computeIfAbsent(guiMap, _ -> new ScreenshotViewer()).init(guiMap.width, guiMap.height);
		});

		// hide the mouse from the map while a screenshot is opened, so nothing under the overlay gets hovered
		bus.addListener(EventPriority.LOWEST, ScreenEvent.Render.Pre.class, event -> {
			if (getOpenViewer(event.getScreen()) == null) return;

			event.setCanceled(true);
			GuiGraphicsExtractor guiGraphics = event.getGuiGraphics();
			guiGraphics.extractWithoutMouse(() -> event.getScreen().extractRenderStateWithTooltipAndSubtitles(guiGraphics));
		});

		bus.addListener(ScreenEvent.Render.Post.class, event -> {
			if (!(event.getScreen() instanceof GuiMap guiMap)) return;
			ScreenshotViewer viewer = VIEWERS.get(guiMap);
			if (viewer == null) return;

			event.getGuiGraphics().nextStratum();
			viewer.extractRenderState(event.getGuiGraphics(), getViewedElement(guiMap));
		});

		bus.addListener(ScreenEvent.MouseButtonPressed.Pre.class, event -> {
			ScreenshotViewer viewer = getOpenViewer(event.getScreen());
			if (viewer == null) return;

			viewer.mouseClicked(event.getMouseButtonEvent(), event.isDoubleClick());
			event.setCanceled(true);
		});

		bus.addListener(ScreenEvent.MouseButtonReleased.Pre.class, event -> {
			if (!(event.getScreen() instanceof GuiMap guiMap)) return;
			ScreenshotViewer viewer = VIEWERS.get(guiMap);
			if (viewer == null) return;

			if (viewer.isOpen()) {
				event.setCanceled(true);
			} else if (event.getButton() == InputConstants.MOUSE_BUTTON_LEFT && isClickOnMap(guiMap)) {
				viewer.onElementClicked(getViewedElement(guiMap));
			}
		});

		bus.addListener(ScreenEvent.MouseScrolled.Pre.class, event -> {
			if (getOpenViewer(event.getScreen()) != null) event.setCanceled(true);
		});

		bus.addListener(ScreenEvent.KeyPressed.Pre.class, event -> {
			ScreenshotViewer viewer = getOpenViewer(event.getScreen());
			if (viewer == null) return;

			viewer.keyPressed(event.getKeyEvent());
			event.setCanceled(true);
		});

		bus.addListener(ScreenEvent.KeyReleased.Pre.class, event -> {
			if (getOpenViewer(event.getScreen()) != null) event.setCanceled(true);
		});

		bus.addListener(ScreenEvent.CharacterTyped.Pre.class, event -> {
			if (getOpenViewer(event.getScreen()) != null) event.setCanceled(true);
		});
	}

	private static @Nullable ScreenshotViewer getOpenViewer(Object screen) {
		if (!(screen instanceof GuiMap guiMap)) return null;
		ScreenshotViewer viewer = VIEWERS.get(guiMap);
		return viewer != null && viewer.isOpen() ? viewer : null;
	}

	private static @Nullable Object getViewedElement(GuiMap guiMap) {
		HoveredMapElementHolder<?, ?> viewed = (HoveredMapElementHolder<?, ?>) read(guiMap, "viewed");
		return viewed == null ? null : viewed.getElement();
	}

	/** Mirrors the condition under which GuiMap.mouseReleased considers that the map has been clicked */
	private static boolean isClickOnMap(GuiMap guiMap) {
		MapMouseButtonPress press = (MapMouseButtonPress) read(guiMap, "leftMouseButton");
		return press != null && press.isDown
				&& Math.abs(press.pressedAtX - (int) Misc.getMouseX(MINECRAFT, SupportMods.vivecraft)) < CLICK_TOLERANCE
				&& Math.abs(press.pressedAtY - (int) Misc.getMouseY(MINECRAFT, SupportMods.vivecraft)) < CLICK_TOLERANCE;
	}

	private static @Nullable Object read(GuiMap guiMap, String fieldName) {
		try {
			Field field = GuiMap.class.getDeclaredField(fieldName);
			field.setAccessible(true);
			return field.get(guiMap);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Unsupported version of Xaero's World Map", e);
		}
	}
}
