package me.Azz_9.screenshot_overhaul.compat;

import net.irisshaders.iris.Iris;

import org.jspecify.annotations.NonNull;

import me.azz_9.flex_lib.platform.FlexMods;

public class IrisCompat {

	public static @NonNull String getShaderName() {
		if (FlexMods.isIrisLoaded() && !Iris.getCurrentPackName().equals("(off)")) {
			int lastDotIndex = Iris.getCurrentPackName().lastIndexOf('.');
			if (lastDotIndex == -1) return Iris.getCurrentPackName();
			return Iris.getCurrentPackName().substring(0, lastDotIndex);
		}
		return "";
	}
}
