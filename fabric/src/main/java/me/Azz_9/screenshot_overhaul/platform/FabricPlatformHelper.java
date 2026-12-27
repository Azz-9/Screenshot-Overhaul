package me.Azz_9.screenshot_overhaul.platform;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import me.Azz_9.screenshot_overhaul.compat.IrisCompat;
import me.Azz_9.screenshot_overhaul.platform.services.IPlatformHelper;

public class FabricPlatformHelper implements IPlatformHelper {

	@Override
	public @NonNull String getShaderName() {
		return IrisCompat.getShaderName();
	}

	@Override
	public void registerOnJoinWorldEvent(@NonNull Runnable runnable) {
		ClientPlayConnectionEvents.JOIN.register((_, _, _) -> runnable.run());
	}

	@Override
	public void registerOnStartTickEvent(@NonNull Runnable runnable) {
		ClientTickEvents.START_CLIENT_TICK.register(_ -> runnable.run());
	}

	@Override
	public @Nullable ScreenRectangle scissorStackPeek(GuiGraphicsExtractor graphics) {
		return graphics.scissorStack.peek();
	}
}
