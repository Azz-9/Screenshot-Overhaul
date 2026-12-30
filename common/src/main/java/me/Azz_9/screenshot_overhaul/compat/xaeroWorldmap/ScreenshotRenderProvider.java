package me.Azz_9.screenshot_overhaul.compat.xaeroWorldmap;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

import java.util.Iterator;
import java.util.Objects;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import xaero.map.WorldMapSession;
import xaero.map.element.render.ElementRenderLocation;
import xaero.map.element.render.ElementRenderProvider;
import xaero.map.world.MapWorld;

public class ScreenshotRenderProvider extends ElementRenderProvider<Screenshot, ScreenshotRenderContext> {

	private @Nullable Iterator<Screenshot> iterator;

	@Override
	public void begin(ElementRenderLocation location, ScreenshotRenderContext ctx) {
		if (!Config.showScreenshotsOnXaerosWorldMap.value()) {
			iterator = null;
			return;
		}

		MapWorld mapWorld = WorldMapSession.getCurrentSession().getMapProcessor().getMapWorld();
		ResourceKey<Level> currentDim = mapWorld.getCurrentDimension().getDimId();

		iterator = ScreenshotLibrary.list().getScreenshots().stream()
				.filter(s -> s.hasBeenTakenInTheCurrentWorldOrServer() &&
						Objects.equals(s.getMetadata().getDimension(), currentDim.identifier()))
				.iterator();
	}

	@Override
	public boolean hasNext(ElementRenderLocation location, ScreenshotRenderContext ctx) {
		return iterator != null && iterator.hasNext();
	}

	@Override
	public Screenshot getNext(ElementRenderLocation location, ScreenshotRenderContext ctx) {
		return Objects.requireNonNull(iterator).next();
	}

	@Override
	public void end(ElementRenderLocation location, ScreenshotRenderContext ctx) {
		iterator = null;
	}
}
