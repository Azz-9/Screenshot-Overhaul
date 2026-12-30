package me.Azz_9.screenshot_overhaul.client.screenshot;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import java.nio.file.Files;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.compat.journeyMap.JourneyMapIntegration;
import me.azz_9.flex_lib.platform.FlexMods;

/** The screenshots directory the game uses: what it holds and the states of its screenshots. */
public final class ScreenshotLibrary {

	private static volatile ScreenshotList list = createList();

	/** Belongs to a directory: replaced with it. */
	private static volatile ScreenshotStates states = new ScreenshotStates(Config.getAbsoluteScreenshotsDir());

	private ScreenshotLibrary() {
	}

	private static ScreenshotList createList() {
		return new ScreenshotList(
				Config::getAbsoluteScreenshotsDir,
				Config::getAbsoluteRecycleBinDir,
				task -> MINECRAFT.execute(task),
				() -> {
					if (FlexMods.isJourneyMapLoaded()) JourneyMapIntegration.onScreenshotListChange();
				}
		);
	}

	/** As when the game starts, for the tests: nothing is read until {@link #load}. */
	static void reset() {
		list.stopWatching();
		list = createList();
		states = new ScreenshotStates(Config.getAbsoluteScreenshotsDir());
	}

	public static ScreenshotList list() {
		return list;
	}

	/** Do not keep it: it is another one once the user chose another directory. */
	public static ScreenshotStates states() {
		return states;
	}

	public static void load() {
		list.loadAsync();
		states.load();
	}

	/** To call when the option changed. */
	public static void onScreenshotsDirectoryChanged() {
		// the user may have deleted the previous directory: do not create it again
		if (Files.isDirectory(states.directory())) states.save();

		ScreenshotStates newStates = new ScreenshotStates(Config.getAbsoluteScreenshotsDir());
		newStates.load();
		states = newStates;
		list.onDirectoryChanged();
	}

	/** To call when the option changed: the list skips the recycle bin when it is inside the screenshots directory. */
	public static void onRecycleBinDirectoryChanged() {
		list.onDirectoryChanged();
	}
}
