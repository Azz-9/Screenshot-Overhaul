package me.Azz_9.screenshot_overhaul.api;

import net.minecraft.client.gui.screens.Screen;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Function;

import me.Azz_9.flex_lib.client.config.ConfigOption;
import me.Azz_9.flex_lib.client.config.ConfigSession;
import me.Azz_9.flex_lib.client.config.gui.ConfigTab;
import me.Azz_9.flex_lib.client.config.gui.FlexConfigs;
import me.Azz_9.screenshot_overhaul.Constants;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.platform.Services;

/**
 * The API of Screenshot Overhaul for addons. The config system is the one of Flex Lib: an addon declares its values in
 * its own {@code ModConfig} and shows them in a {@link ConfigTab}.
 *
 * <pre>{@code
 * ModConfig config = ModConfig.create("my_addon");
 * ConfigEntry<Boolean> enabled = config.bool("enabled", true);
 *
 * ScreenshotOverhaulApi.registerConfigTab(context -> {
 *     context.getSession().addConfig(config);
 *     BooleanOption option = BooleanOption.builder(enabled)
 *             .dependsOn(context.getEnableWholeMod())
 *             .build();
 *     return ConfigTab.builder("my_addon.config.tab").option(option).build();
 * });
 * }</pre>
 */
public class ScreenshotOverhaulApi {

	private ScreenshotOverhaulApi() {
	}

	/**
	 * Adds a tab to the config screen of Screenshot Overhaul. The factory is called each time the screen is opened: build
	 * the options in it, an option keeps its working value.
	 */
	public static void registerConfigTab(@NonNull Function<SettingsContext, ConfigTab> factory) {
		FlexConfigs.registerTab(Constants.MOD_ID, session -> factory.apply(new Context(session)));
	}

	public static @NonNull Path getConfigDirectory() {
		return Services.PLATFORM.getConfigDir();
	}

	public static @NonNull Screen getSettingsScreen(@Nullable Screen parent) {
		return ConfigFlexLib.screen(parent);
	}

	private record Context(@NonNull ConfigSession session) implements SettingsContext {

		@Override
		@SuppressWarnings("unchecked")
		public @NonNull ConfigOption<Boolean> getEnableWholeMod() {
			for (ConfigOption<?> option : session.options()) {
				if (option.entry() == ConfigFlexLib.enableWholeMod) return (ConfigOption<Boolean>) option;
			}
			throw new IllegalStateException("The config screen has no 'enable whole mod' option");
		}

		@Override
		public @NonNull ConfigSession getSession() {
			return session;
		}
	}
}
