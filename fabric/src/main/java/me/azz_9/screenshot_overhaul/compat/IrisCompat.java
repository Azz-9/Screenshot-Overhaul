package me.azz_9.screenshot_overhaul.compat;

import net.irisshaders.iris.Iris;

import me.azz_9.flex_lib.platform.FlexMods;

public class IrisCompat {

	public static String getShaderName() {
		if (FlexMods.isIrisLoaded() && !Iris.getCurrentPackName().equals("(off)")) {
			int lastDotIndex = Iris.getCurrentPackName().lastIndexOf('.');
			if (lastDotIndex == -1) return Iris.getCurrentPackName();
			return Iris.getCurrentPackName().substring(0, lastDotIndex);
		}
		return "";
	}
}
