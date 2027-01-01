package me.azz_9.screenshot_overhaul.testing;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import org.jspecify.annotations.Nullable;

import me.azz_9.screenshot_overhaul.platform.services.IPlatformHelper;

/** The loader of the tests, for the mod. */
public final class FakePlatformHelper implements IPlatformHelper {

	public static final String SHADER = "Test Shader";

	@Override
	public String getShaderName() {
		return SHADER;
	}

	@Override
	public void registerOnJoinWorldEvent(final Runnable runnable) {
	}

	@Override
	public void registerOnStartTickEvent(final Runnable runnable) {
	}

	@Override
	public @Nullable ScreenRectangle scissorStackPeek(final GuiGraphicsExtractor graphics) {
		return null;
	}
}
