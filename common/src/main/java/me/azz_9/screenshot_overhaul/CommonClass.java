package me.azz_9.screenshot_overhaul;

import static me.azz_9.screenshot_overhaul.Constants.MOD_ID;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

import me.azz_9.flex_lib.client.FlexKeybinds;
import me.azz_9.flex_lib.client.config.gui.FlexConfigs;
import me.azz_9.flex_lib.platform.FlexMods;
import me.azz_9.screenshot_overhaul.client.Colors;
import me.azz_9.screenshot_overhaul.client.ScreenshotFlash;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.azz_9.screenshot_overhaul.client.panorama.PanoramaHolder;
import me.azz_9.screenshot_overhaul.client.preview.ScreenshotPreview;
import me.azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.azz_9.screenshot_overhaul.compat.journeyMap.JourneyMapIntegration;
import me.azz_9.screenshot_overhaul.platform.Services;

// This class is part of the common project meaning it is shared between all supported loaders. Code written here can only
// import and access the vanilla codebase, libraries used by vanilla, and optionally third party libraries that provide
// common compatible binaries. This means common code can not directly use loader specific concepts such as NeoForge events
// however it will be compatible with all supported mod loaders.
public class CommonClass {

	@SuppressWarnings("NullAway.Init") // set by init()
	public static Minecraft MINECRAFT;

	public static final KeyMapping.Category KEYBIND_CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "screenshot-overhaul"));

	private static @Nullable KeyMapping panoramaScreenshot;

	public static final TickScheduler TICK_SCHEDULER = new TickScheduler();
	public static final ScreenshotFlash SCREENSHOT_FLASH = new ScreenshotFlash(System::currentTimeMillis);

	public static @Nullable KeyMapping getPanoramaScreenshotKeybind() {
		return panoramaScreenshot;
	}

	// The loader specific projects are able to import and use any code from the common project. This allows you to
	// write the majority of your code here and load it from your loader specific projects. This example has some
	// code that gets invoked by the entry point of the loader specific projects.
	public static void init() {

		// It is common for all supported loaders to provide a similar feature that can not be used directly in the
		// common code. A popular way to get around this is using Java's built-in service loader feature to create
		// your own abstraction layer. You can learn more about this in our provided services class. In this example
		// we have an interface in the common code and use a loader specific implementation to delegate our call to
		// the platform specific approach.

		MINECRAFT = Minecraft.getInstance();

		// the config is loaded when ConfigFlexLib is first used
		Config.screenshotsDir.addListener(_ -> ScreenshotLibrary.onScreenshotsDirectoryChanged());
		Config.recycleBinDir.addListener(_ -> ScreenshotLibrary.onRecycleBinDirectoryChanged());
		FlexConfigs.registerScreen(Constants.MOD_ID, Config::screen);

		if (FlexMods.isJourneyMapLoaded()) {
			Config.showScreenshotsOnJourneyMap.addListener(_ -> JourneyMapIntegration.onScreenshotListChange());
		}

		// load screenshots
		ScreenshotLibrary.load();
		Optional<UUID> selectedPanoramaUUID = Config.selectedPanoramaUUID.value();
		if (selectedPanoramaUUID.isPresent()) {
			ScreenshotLibrary.list().whenPanoramasLoaded(panoramas -> {
				Panorama selectedPanorama = null;
				for (Panorama panorama : panoramas) {
					if (selectedPanoramaUUID.get().equals(panorama.uuid())) {
						selectedPanorama = panorama;
					}
				}
				if (selectedPanorama != null) PanoramaHolder.usePanoramaAsync(selectedPanorama);
			});
		}

		Services.PLATFORM.registerOnStartTickEvent(TICK_SCHEDULER::tick);

		Services.PLATFORM.registerOnJoinWorldEvent(() -> {
			if (FlexMods.isJourneyMapLoaded()) {
				JourneyMapIntegration.init();
			}
		});
	}

	public static void initKeyMappings() {
		// panorama screenshot
		panoramaScreenshot = FlexKeybinds.register(new KeyMapping("screenshot_overhaul.controls.panorama_screenshot", InputConstants.Type.KEYBOARD, InputConstants.KEY_F9, KEYBIND_CATEGORY));
	}

	public static boolean handleGlobalKeyPressHook(InputConstants.Key key) {
		if (getPanoramaScreenshotKeybind() != null && getPanoramaScreenshotKeybind().matches(key)) {
			Component text = MINECRAFT.grabPanoramixScreenshot(Config.getAbsoluteScreenshotsDir().toFile());
			if (Config.showChatMessage.value()) {
				MINECRAFT.showDebugChat(text);
			}
			return true;
		}

		return false;
	}

	// return whether the base render method should be canceled
	public static boolean hudRenderHook(final GuiGraphicsExtractor graphics) {
		// screenshot preview
		if (MINECRAFT.gui.screen() == null && !MINECRAFT.gui.hud.isHidden())
			ScreenshotPreview.render(graphics);

		// screenshot flash
		if (MINECRAFT.gui.screen() == null)
			renderScreenshotFlash(graphics);

		return false;
	}

	public static void screenRenderTailHook(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		renderScreenshotFlash(graphics);
	}

	private static void renderScreenshotFlash(GuiGraphicsExtractor graphics) {
		float opacity = SCREENSHOT_FLASH.opacity();
		if (Config.screenshotFlash.value() && opacity > 0) {
			graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ARGB.color(opacity, Colors.WHITE));
		}
	}

	/** Can be called from any thread, unlike the scheduler. */
	public static void runLater(Runnable runnable, int delayTicks) {
		MINECRAFT.execute(() -> TICK_SCHEDULER.schedule(runnable, delayTicks));
	}
}
