package me.Azz_9.screenshot_overhaul.compat;

import me.Azz_9.screenshot_overhaul.platform.Services;
import me.azz_9.flex_lib.FlexConstants;

public class CompatManager {

	private CompatManager() {
	}

	public static boolean irisPresent() {
		return Services.PLATFORM.isModLoaded(FlexConstants.IRIS_ID);
	}

	public static boolean xaerosWorldMapPresent() {
		return Services.PLATFORM.isModLoaded(FlexConstants.XAERO_WORLD_MAP_ID);
	}

	public static boolean journeyMapPresent() {
		return Services.PLATFORM.isModLoaded(FlexConstants.JOURNEY_MAP_ID);
	}

	public static boolean modMenuPresent() {
		return Services.PLATFORM.isModLoaded(FlexConstants.MODMENU_ID);
	}
}
