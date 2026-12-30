package me.Azz_9.screenshot_overhaul.client.texture;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.NativeImage;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

/** The images are loaded in the background, then sent to the graphics card on the render thread. */
class PanoramaTextureTest extends GameTestSupport {

	private final NativeImage[] images = Stream.generate(() -> new NativeImage(4, 4, false)).limit(6).toArray(NativeImage[]::new);

	private boolean areFreed() {
		return Arrays.stream(images).allMatch(NativeImage::isClosed);
	}

	@Test
	void theImagesThatAreStillLoadingAreFreed() {
		CompletableFuture<Void> started = new CompletableFuture<>();
		CompletableFuture<NativeImage[]> loading = new CompletableFuture<>();
		PanoramaTexture texture = new PanoramaTexture(() -> {
			started.complete(null);
			return loading.join();
		});
		await("the loading", started::isDone);

		texture.close();
		loading.complete(images);

		awaitTasks("the images to be freed", this::areFreed);
		assertNull(texture.getCubeMap());
	}

	@Test
	void theImagesThatWaitForTheRenderThreadAreFreed() {
		PanoramaTexture texture = new PanoramaTexture(() -> images);
		await("the images", game::hasTasks);

		texture.close();
		game.runTasks();

		assertTrue(areFreed());
	}
}
