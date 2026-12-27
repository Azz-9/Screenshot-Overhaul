package me.Azz_9.screenshot_overhaul.platform.services;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/** What Flex Lib does not have in {@code FlexPlatform}. */
public interface IPlatformHelper {

	@NonNull String getShaderName();

	void registerOnJoinWorldEvent(@NonNull Runnable runnable);

	void registerOnStartTickEvent(@NonNull Runnable runnable);

	@NonNull KeyMapping registerKeyMapping(@NonNull KeyMapping keyMapping);

	@Nullable ScreenRectangle scissorStackPeek(GuiGraphicsExtractor graphics);
}