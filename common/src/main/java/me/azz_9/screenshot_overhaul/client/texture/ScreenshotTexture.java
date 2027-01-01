package me.azz_9.screenshot_overhaul.client.texture;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.util.Util;

import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import me.azz_9.screenshot_overhaul.client.ImageScaler;

public final class ScreenshotTexture implements AutoCloseable {

	private final CompletableFuture<NativeImage> imageFuture = new CompletableFuture<>();

	private @Nullable TextureResources texture;
	// Kept until close(), like the former DynamicTexture kept its pixels
	private @Nullable NativeImage image;
	private final Path file;
	private volatile boolean closed = false;

	private ScreenshotTexture(Path file, int maxSize) {
		this(file, () -> {
			try (InputStream in = Files.newInputStream(file)) {
				NativeImage img = NativeImage.read(in);
				return ImageScaler.downscale(img, maxSize);
			} catch (Exception e) {
				return null;
			}
		});
	}

	/** @param loader called in the background */
	ScreenshotTexture(Path file, Supplier<@Nullable NativeImage> loader) {
		this.file = file;

		Util.backgroundExecutor().execute(() -> load(loader));
	}

	private void load(Supplier<@Nullable NativeImage> loader) {
		if (closed) return;
		try {
			NativeImage loadedImage = loader.get();
			// closed in the meantime: nobody else will free it
			if (!imageFuture.complete(loadedImage) && loadedImage != null) loadedImage.close();
		} catch (Throwable t) {
			imageFuture.completeExceptionally(t);
		}
	}

	public static ScreenshotTexture loadSmallThumbnail(Path file) {
		return new ScreenshotTexture(file, 128); // 128x72
	}

	public static ScreenshotTexture loadThumbnail(Path file) {
		return new ScreenshotTexture(file, 512); // 512x288
	}

	public static ScreenshotTexture loadScreenshot(Path file) {
		return new ScreenshotTexture(file, 1920); // 1920x1080
	}

	public Path getFile() {
		return file;
	}

	public @Nullable TextureResources getTexture() {
		if (closed) return null;

		if (texture != null) {
			return texture;
		}

		if (!imageFuture.isDone()) {
			return null;
		}

		NativeImage loadedImage;
		try {
			loadedImage = imageFuture.join();
		} catch (Exception e) {
			return null;
		}

		if (loadedImage == null) return null;

		// Same sampler as the former DynamicTexture (repeat, nearest)
		texture = TextureResources.from2dImage(() -> "screenshot_texture", loadedImage);
		image = loadedImage;

		return texture;
	}

	public boolean isReady() {
		return imageFuture.isDone();
	}

	public boolean isClosed() {
		return closed;
	}

	public void whenReady(BiConsumer<NativeImage, Throwable> consumer) {
		imageFuture.whenComplete(consumer);
	}

	public int width() {
		if (getTexture() == null || image == null) return 0;
		return image.getWidth();
	}

	public int height() {
		if (getTexture() == null || image == null) return 0;
		return image.getHeight();
	}

	@Override
	public void close() {
		if (closed) return;
		closed = true;

		if (texture != null) {
			texture.close();
			texture = null;
		}

		if (image != null) {
			image.close();
			image = null;
		}

		// if it is still loading, the image is freed at the end of the loading
		if (!imageFuture.cancel(true) && !imageFuture.isCompletedExceptionally()) {
			NativeImage loadedImage = imageFuture.join();
			if (loadedImage != null) loadedImage.close();
		}
	}
}
