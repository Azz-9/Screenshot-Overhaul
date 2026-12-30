package me.Azz_9.screenshot_overhaul.testing;

import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

import me.azz_9.flex_lib.platform.services.IPlatformHelper;

/** The loader of the tests, for Flex Lib: no other mod is loaded unless a test adds it to {@link #LOADED_MODS}. */
public final class FakeFlexPlatform implements IPlatformHelper {

	public static final Set<String> LOADED_MODS = new HashSet<>();

	@Override
	public String getPlatformName() {
		return "test";
	}

	@Override
	public boolean isModLoaded(final String modId) {
		return LOADED_MODS.contains(modId);
	}

	@Override
	public Optional<String> getModVersion(final String modId) {
		return Optional.empty();
	}

	@Override
	public boolean isDevelopmentEnvironment() {
		return true;
	}

	@Override
	public Path getConfigDir() {
		return FakeMinecraft.GAME_DIRECTORY.resolve("config");
	}

	@Override
	public void registerConfigScreen(final String modId, final UnaryOperator<Screen> factory) {
	}
}
