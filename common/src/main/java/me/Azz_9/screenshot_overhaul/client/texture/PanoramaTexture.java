package me.Azz_9.screenshot_overhaul.client.texture;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.Constants.MOD_ID;
import static me.Azz_9.screenshot_overhaul.client.panorama.PanoramaHolder.loadImages;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import me.Azz_9.screenshot_overhaul.client.ImageScaler;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;

public class PanoramaTexture implements AutoCloseable {
	private static final AtomicInteger ID_COUNTER = new AtomicInteger(0);

	private final CompletableFuture<PanoramaCubeMap> cubeMapFuture = new CompletableFuture<>();

	private volatile boolean closed = false;

	private PanoramaTexture(Panorama panorama, int size) {
		this(() -> loadDownscaledImages(panorama, size));
	}

	/** @param loader called in the background, gives the six faces */
	PanoramaTexture(Supplier<NativeImage @Nullable []> loader) {
		CompletableFuture.supplyAsync(() -> closed ? null : loader.get(), Util.backgroundExecutor())
				.whenCompleteAsync(this::upload, MINECRAFT);
	}

	public static PanoramaTexture loadThumbnail(Panorama panorama) {
		return new PanoramaTexture(panorama, 512);
	}

	private static NativeImage @Nullable [] loadDownscaledImages(Panorama panorama, int size) {
		NativeImage[] images = loadImages(panorama);
		if (images == null) return null;

		List<CompletableFuture<NativeImage>> futures = Arrays.stream(images)
				.map(nativeImage -> CompletableFuture.supplyAsync(
						() -> ImageScaler.downscale(nativeImage, size),
						Util.backgroundExecutor()
				))
				.toList();

		return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
				.thenApply(v -> futures.stream()
						.map(CompletableFuture::join)
						.toArray(NativeImage[]::new)
				)
				.join();
	}

	/** Makes the cube map from the images, which are not needed afterward, even if the texture was closed in the meantime. */
	private void upload(NativeImage @Nullable [] images, @Nullable Throwable error) {
		if (error != null) {
			cubeMapFuture.completeExceptionally(error);
			return;
		}
		if (images == null) {
			cubeMapFuture.complete(null);
			return;
		}

		try {
			if (closed) return;
			PanoramaCubeMap cubeMap = createCubeMap(images);
			if (!cubeMapFuture.complete(cubeMap)) cubeMap.close();
		} catch (Throwable t) {
			cubeMapFuture.completeExceptionally(t);
		} finally {
			for (NativeImage image : images) image.close();
		}
	}

	private static PanoramaCubeMap createCubeMap(NativeImage[] images) {
		PanoramaCubeMap cubeMap = new PanoramaCubeMap(
				Identifier.fromNamespaceAndPath(MOD_ID,
						"dynamic/panorama_widget_" + ID_COUNTER.getAndIncrement())
		);
		cubeMap.uploadTexture(images);
		return cubeMap;
	}

	public boolean isReady() {
		return cubeMapFuture.isDone();
	}

	public @Nullable PanoramaCubeMap getCubeMap() {
		if (closed || !cubeMapFuture.isDone()) {
			return null;
		}

		return cubeMapFuture.join();
	}

	@Override
	public void close() {
		if (closed) return;
		closed = true;

		// if it is still loading, the images are freed by upload
		if (!cubeMapFuture.cancel(true) && !cubeMapFuture.isCompletedExceptionally()) {
			PanoramaCubeMap cubeMap = cubeMapFuture.join();
			if (cubeMap != null) cubeMap.close();
		}
	}
}
