package me.Azz_9.screenshot_overhaul.platform;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import me.Azz_9.screenshot_overhaul.compat.IrisCompat;
import me.Azz_9.screenshot_overhaul.platform.services.IPlatformHelper;

public class NeoForgePlatformHelper implements IPlatformHelper {

	public static IEventBus eventBus;

	@Override
	public @NonNull String getShaderName() {
		return IrisCompat.getShaderName();
	}

	@Override
	public void registerOnJoinWorldEvent(@NonNull Runnable runnable) {
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> runnable.run());
	}

	@Override
	public void registerOnStartTickEvent(@NonNull Runnable runnable) {
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> runnable.run());
	}

	@Override
	public @NonNull KeyMapping registerKeyMapping(@NonNull KeyMapping keyMapping) {
		eventBus.addListener((RegisterKeyMappingsEvent event) -> event.register(keyMapping));
		return keyMapping;
	}

	@Override
	public @Nullable ScreenRectangle scissorStackPeek(GuiGraphicsExtractor graphics) {
		return graphics.peekScissorStack();
	}
}