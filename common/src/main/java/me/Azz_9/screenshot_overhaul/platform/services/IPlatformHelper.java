package me.Azz_9.screenshot_overhaul.platform.services;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import org.jspecify.annotations.Nullable;

/** What Flex Lib does not have. */
public interface IPlatformHelper {

	String getShaderName();

	void registerOnJoinWorldEvent(Runnable runnable);

	void registerOnStartTickEvent(Runnable runnable);

	@Nullable ScreenRectangle scissorStackPeek(GuiGraphicsExtractor graphics);
}
