package me.azz_9.screenshot_overhaul.platform;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import org.jspecify.annotations.Nullable;

import me.azz_9.screenshot_overhaul.compat.IrisCompat;
import me.azz_9.screenshot_overhaul.platform.services.IPlatformHelper;

public class NeoForgePlatformHelper implements IPlatformHelper {

	@Override
	public String getShaderName() {
		return IrisCompat.getShaderName();
	}

	@Override
	public void registerOnJoinWorldEvent(Runnable runnable) {
		NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> runnable.run());
	}

	@Override
	public void registerOnStartTickEvent(Runnable runnable) {
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> runnable.run());
	}

	@Override
	public @Nullable ScreenRectangle scissorStackPeek(GuiGraphicsExtractor graphics) {
		return graphics.peekScissorStack();
	}
}
