package me.Azz_9.screenshot_overhaul.testing;

import net.minecraft.SharedConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibrary;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotLibraryReset;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList;
import me.azz_9.flex_lib.config.ConfigEntry;

/**
 * Base of the tests that need the game: each one starts with the default config, an empty screenshots directory and no
 * favorite. The config and the states of the screenshots are static, hence the reset.
 */
public abstract class GameTestSupport {

	private static final long TIMEOUT_MS = 10_000;

	/** Holds the screenshots directory, and what is next to it. */
	@TempDir
	protected Path temp;

	protected FakeMinecraft game;
	protected Path screenshotsDir;

	@BeforeEach
	void resetGame() throws IOException {
		SharedConstants.tryDetectVersion();
		game = FakeMinecraft.install();
		FakeFlexPlatform.LOADED_MODS.clear();
		Config.CONFIG.allEntries().forEach(ConfigEntry::resetToDefault);

		screenshotsDir = Files.createDirectory(temp.toAbsolutePath().normalize().resolve("shots"));
		Config.screenshotsDir.setValue(screenshotsDir);

		ScreenshotLibraryReset.reset();
	}

	/** Windows does not delete a file that is still open: JUnit could not clean {@link #temp} while a list reads it. */
	@AfterEach
	void stopReadingTheFiles() {
		ScreenshotLibraryReset.reset();
		await("the threads of the lists to end", () -> threads("screenshot-").isEmpty());
	}

	// ---------------------------------------------------------------- waiting

	protected static void await(final String what, final BooleanSupplier condition) {
		long end = System.currentTimeMillis() + TIMEOUT_MS;
		while (!condition.getAsBoolean()) {
			if (System.currentTimeMillis() > end) throw new AssertionError("still waiting for " + what);
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	/** Waits for something that ends on the render thread. */
	protected void awaitTasks(final String what, final BooleanSupplier condition) {
		await(what, () -> {
			game.runTasks();
			return condition.getAsBoolean();
		});
	}

	private static Set<Thread> threads(final String prefix) {
		return Thread.getAllStackTraces().keySet().stream()
				.filter(thread -> thread.getName().startsWith(prefix))
				.collect(Collectors.toSet());
	}

	/** Makes {@code list} read its directory, then waits until it watches it. */
	protected static void load(final ScreenshotList list) {
		Set<Thread> previous = threads("screenshot-watcher");
		if (list.isLoaded()) list.onDirectoryChanged();
		else list.loadAsync();
		await("the watcher", () -> !previous.containsAll(threads("screenshot-watcher")));
	}

	/** Makes the galleries know the files of the screenshots directory. */
	protected static void loadScreenshotList() {
		load(ScreenshotLibrary.list());
	}

	// ---------------------------------------------------------------- files

	/** An image of 4x3 pixels. */
	protected static byte[] png() {
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_ARGB), "png", out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Writes an image with {@code metadata} in it. */
	protected static Path writePng(final Path file, final Metadata metadata) {
		try {
			Files.createDirectories(file.getParent());
			return Files.write(file, MetadataUtils.injectIntoBytes(png(), metadata));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	/** A screenshot that exists on the disk; {@code path} is relative to the screenshots directory. */
	protected Screenshot screenshot(final String path, final Metadata metadata) {
		return new Screenshot(writePng(screenshotsDir.resolve(path), metadata).toFile(), metadata);
	}

	protected Screenshot screenshot(final String path) {
		return screenshot(path, Metadata.empty());
	}

	/** A path as the mod writes it, with the separator of the system. */
	protected static String nativePath(final String path) {
		return Path.of(path).toString();
	}
}
