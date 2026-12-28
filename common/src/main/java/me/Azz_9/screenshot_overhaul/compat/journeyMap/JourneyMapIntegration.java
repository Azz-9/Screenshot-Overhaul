package me.Azz_9.screenshot_overhaul.compat.journeyMap;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.Constants.MOD_ID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.awt.geom.Point2D;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.IOverlayListener;
import journeymap.api.v2.client.display.MarkerOverlay;
import journeymap.api.v2.client.display.Overlay;
import journeymap.api.v2.client.fullscreen.ModPopupMenu;
import journeymap.api.v2.client.model.MapImage;
import journeymap.api.v2.client.util.UIState;
import journeymap.api.v2.common.JourneyMapPlugin;
import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.cache.ScreenshotTextureCache;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;

@JourneyMapPlugin(apiVersion = "2.0.0")
public class JourneyMapIntegration implements IClientPlugin {

	@SuppressWarnings("NullAway.Init") // set by JourneyMap, in initialize
	private static IClientAPI api;
	private static final String GROUP_NAME = "screenshots";
	private static final int SCREENSHOTS_WIDTH = 128;

	@Override
	public String getModId() {
		return MOD_ID;
	}

	@Override
	public void initialize(IClientAPI clientAPI) {
		api = clientAPI;
	}

	public static void init() {
		if (!Config.showScreenshotsOnJourneyMap.value()) return;

		ScreenshotList.whenScreenshotsLoaded(screenshots -> {
			for (Screenshot screenshot : screenshots) {
				Metadata metadata = screenshot.getMetadata();
				Integer x = metadata.getX(), y = metadata.getY(), z = metadata.getZ();
				Identifier dimension = metadata.getDimension();
				if (ScreenshotManager.isHiddenFromMap(screenshot.pathRelativeToScreenshotDir())
						|| !screenshot.hasBeenTakenInTheCurrentWorldOrServer()
						|| x == null || y == null || z == null || dimension == null)
					continue;

				ScreenshotTextureCache.getSmallThumbnail(screenshot.file().toPath()).whenReady((nativeImage, throwable) -> {
					if (throwable != null || nativeImage == null) return;

					BlockPos pos = new BlockPos(x, y, z);

					MapImage icon = new MapImage(nativeImage)
							.centerAnchors()
							.setDisplayWidth(SCREENSHOTS_WIDTH)
							.setDisplayHeight((double) nativeImage.getHeight() * SCREENSHOTS_WIDTH / nativeImage.getWidth());

					Overlay marker = new MarkerOverlay(MOD_ID, pos, icon)
							.setDimension(ResourceKey.create(Registries.DIMENSION, dimension))
							.setTitle(screenshot.file().getName())
							.setOverlayGroupName(GROUP_NAME)
							.setActiveUIs(Context.UI.Fullscreen);
					marker.setOverlayListener(new IOverlayListener() {
								@Override
								public void onOverlayMenuPopup(UIState mapState, Point2D.Double mousePosition, BlockPos blockPosition, ModPopupMenu modPopupMenu) {
									modPopupMenu.addMenuItem(
											"screenshot_overhaul.copy",
											_ -> CopyScreenshot.copyToClipboard(screenshot.file(), null, null)
									);

									modPopupMenu.addMenuItem(
											"screenshot_overhaul.hide_from_worldmap",
											_ -> {
												ScreenshotManager.setHiddenFromMap(screenshot.pathRelativeToScreenshotDir(), true);
												try {
													api.remove(marker);
												} catch (Exception e) {
													ScreenshotLogger.error("Couldn't remove marker: {}", e.getMessage());
												}
											}
									);
								}
							});

					MINECRAFT.execute(() -> {
						try {
							api.show(marker);
						} catch (Exception e) {
							ScreenshotLogger.error("Couldn't add screenshot marker on JourneyMap: {}", e.getMessage());
						}
					});
				});
			}
		});
	}

	public static void onScreenshotListChange() {
		if (MINECRAFT.level != null) {
			api.removeAll(MOD_ID);

			init();
		}
	}
}
