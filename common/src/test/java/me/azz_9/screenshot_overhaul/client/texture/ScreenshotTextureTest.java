package me.azz_9.screenshot_overhaul.client.texture;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.platform.NativeImage;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

/** The memory of an image is not managed by Java: an image that is not closed is never freed. */
class ScreenshotTextureTest extends GameTestSupport {

	private static final Path FILE = Path.of("a.png");

	private final NativeImage image = new NativeImage(4, 3, false);

	@Test
	void aLoadedImageIsFreedWithTheTexture() {
		ScreenshotTexture texture = new ScreenshotTexture(FILE, () -> image);
		await("the image", texture::isReady);
		assertFalse(image.isClosed());

		texture.close();

		assertTrue(image.isClosed());
	}

	@Test
	void anImageThatIsStillLoadingIsFreedToo() {
		CompletableFuture<Void> started = new CompletableFuture<>();
		CompletableFuture<NativeImage> loading = new CompletableFuture<>();
		ScreenshotTexture texture = new ScreenshotTexture(FILE, () -> {
			started.complete(null);
			return loading.join();
		});
		await("the loading", started::isDone);

		texture.close();
		loading.complete(image);

		await("the image to be freed", image::isClosed);
		assertNull(texture.getTexture());
	}

	@Test
	void aFileThatCannotBeReadHasNoTexture() {
		ScreenshotTexture texture = ScreenshotTexture.loadThumbnail(screenshotsDir.resolve("missing.png"));
		await("the end of the loading", texture::isReady);
		assertNull(texture.getTexture());
		texture.close();
		image.close();
	}
}
