package me.Azz_9.screenshot_overhaul.api;

import org.jspecify.annotations.NonNull;

import me.azz_9.flex_lib.client.config.ConfigOption;
import me.azz_9.flex_lib.client.config.ConfigSession;

/**
 * What an addon gets when its tab is built, each time the config screen of Screenshot Overhaul is opened.
 */
public interface SettingsContext {

	/**
	 * The "enable whole mod" option of the screen. Give it to {@code dependsOn(...)} so that the options of the addon
	 * are disabled with the mod.
	 */
	@NonNull ConfigOption<Boolean> getEnableWholeMod();

	/**
	 * The session of the screen: the options of the tab are saved and cancelled with it. Use
	 * {@link ConfigSession#addConfig} to save the {@code ModConfig} of the addon with the others, and
	 * {@link ConfigSession#onSave} to run something once everything is saved.
	 */
	@NonNull ConfigSession getSession();
}
