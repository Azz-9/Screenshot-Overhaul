package me.azz_9.screenshot_overhaul.testing;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.platform.TextInputManager;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.GameNarrator;
import net.minecraft.client.InputType;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

import me.azz_9.screenshot_overhaul.CommonClass;
import sun.misc.Unsafe;

/**
 * The running game of the tests, after the one of Flex Lib: a directory, a font whose characters are all 6 pixels wide
 * and the server the player is on. Everything else is null. No constructor runs, since the one of {@link Minecraft}
 * starts the game.
 */
public final class FakeMinecraft extends Minecraft {

	/** In the temporary directory of the tests, and emptied when they start. */
	public static final Path GAME_DIRECTORY = createGameDirectory();

	private static final int CHAR_WIDTH = 6;
	private static final Unsafe UNSAFE = unsafe();

	private static @Nullable FakeMinecraft installed;

	private Queue<Runnable> tasks;
	private @Nullable ServerData currentServer;

	private FakeMinecraft() {
		super(null);
		throw new AssertionError("only allocated");
	}

	/** The game the mod and {@link Minecraft#getInstance()} see from now on: the same for all the tests, reset. */
	public static synchronized FakeMinecraft install() {
		if (installed == null) {
			FakeMinecraft game = allocate(FakeMinecraft.class);
			game.tasks = new ConcurrentLinkedQueue<>();
			set(game, "gameDirectory", GAME_DIRECTORY.toFile());
			set(game, "font", new Font(new FixedWidthFont()));
			set(game, "gui", allocate(Gui.class));
			set(game, "keyboardHandler", allocate(KeyboardHandler.class));
			set(game, "mouseHandler", allocate(FakeMouseHandler.class));
			set(game, "soundManager", allocate(SilentSoundManager.class));
			set(game, "narrator", allocate(SilentNarrator.class));
			try {
				Field instance = Minecraft.class.getDeclaredField("instance");
				instance.setAccessible(true);
				instance.set(null, game);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
			CommonClass.MINECRAFT = game;
			installed = game;
		}
		installed.tasks.clear();
		installed.currentServer = null;
		return installed;
	}

	/** Puts the player on a server, or on none. */
	public void setCurrentServer(final @Nullable String ip) {
		currentServer = ip == null ? null : new ServerData("server", ip, ServerData.Type.OTHER);
	}

	@Override
	public @Nullable ServerData getCurrentServer() {
		return currentServer;
	}

	@Override
	public @Nullable IntegratedServer getSingleplayerServer() {
		return null;
	}

	/** Kept until {@link #runTasks()}: the tests have no game loop. */
	@Override
	public void execute(final Runnable command) {
		tasks.add(command);
	}

	public boolean hasTasks() {
		return !tasks.isEmpty();
	}

	/** Runs what was left for the render thread. */
	public void runTasks() {
		for (Runnable task = tasks.poll(); task != null; task = tasks.poll()) task.run();
	}

	/** No resource pack. */
	@Override
	public ResourceManager getResourceManager() {
		return ResourceManager.Empty.INSTANCE;
	}

	@Override
	public boolean hasShiftDown() {
		return false;
	}

	@Override
	public InputType getLastInputType() {
		return InputType.MOUSE;
	}

	@Override
	public @Nullable Window getWindow() {
		return null;
	}

	@Override
	public TextInputManager textInputManager() {
		return allocate(FakeTextInputManager.class);
	}

	private static final class SilentNarrator extends GameNarrator {
		private SilentNarrator() {
			super(null);
		}

		@Override
		public boolean isActive() {
			return false;
		}
	}

	private static final class SilentSoundManager extends SoundManager {
		private SilentSoundManager() {
			super(null);
		}

		@Override
		public SoundEngine.PlayResult play(final SoundInstance sound) {
			return SoundEngine.PlayResult.NOT_STARTED;
		}
	}

	private static final class FakeMouseHandler extends MouseHandler {
		private FakeMouseHandler() {
			super(null);
		}

		@Override
		public double getScaledXPos(final Window window) {
			return -1;
		}

		@Override
		public double getScaledYPos(final Window window) {
			return -1;
		}
	}

	private static final class FakeTextInputManager extends TextInputManager {
		private FakeTextInputManager() {
			super(null);
		}

		@Override
		public void onTextInputFocusChange(final Object owner, final boolean focused) {
		}
	}

	private record FixedWidthFont() implements Font.Provider, GlyphSource {
		@Override
		public GlyphSource glyphs(final FontDescription description) {
			return this;
		}

		@Override
		public @Nullable EffectGlyph effect() {
			return null;
		}

		@Override
		public BakedGlyph getGlyph(final int codepoint) {
			return new PlainGlyph();
		}

		@Override
		public BakedGlyph getRandomGlyph(final RandomSource random, final int width) {
			return new PlainGlyph();
		}
	}

	private record PlainGlyph() implements BakedGlyph {
		@Override
		public GlyphInfo info() {
			return GlyphInfo.simple(CHAR_WIDTH);
		}

		@Override
		public TextRenderable.@Nullable Styled createGlyph(final float x, final float y, final int color, final int shadowColor, final Style style, final float boldOffset, final float shadowOffset) {
			return null;
		}
	}

	// ---------------------------------------------------------------- without the constructors

	private static Path createGameDirectory() {
		Path directory = Path.of(System.getProperty("java.io.tmpdir"), "screenshot_overhaul_game").toAbsolutePath().normalize();
		try {
			if (Files.exists(directory)) {
				List<Path> old;
				try (Stream<Path> files = Files.walk(directory)) {
					old = files.sorted(Comparator.reverseOrder()).toList();
				}
				for (Path file : old) Files.delete(file);
			}
			return Files.createDirectories(directory);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Unsafe unsafe() {
		try {
			Field field = Unsafe.class.getDeclaredField("theUnsafe");
			field.setAccessible(true);
			return (Unsafe) field.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static <T> T allocate(final Class<T> type) {
		try {
			return type.cast(UNSAFE.allocateInstance(type));
		} catch (InstantiationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Sets a final field of {@link Minecraft}. */
	@SuppressWarnings("removal")
	private static void set(final FakeMinecraft game, final String field, final Object value) {
		try {
			UNSAFE.putObject(game, UNSAFE.objectFieldOffset(Minecraft.class.getDeclaredField(field)), value);
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException(e);
		}
	}
}
