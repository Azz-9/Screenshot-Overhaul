package me.Azz_9.screenshot_overhaul.client.texture;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.util.Util;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import me.Azz_9.screenshot_overhaul.client.ImageScaler;

public final class ScreenshotTexture implements AutoCloseable {

	private final @NonNull CompletableFuture<NativeImage> imageFuture;

	private @Nullable TextureResources texture;
	// Kept until close(), like the former DynamicTexture kept its pixels
	private @Nullable NativeImage image;
	private final @NonNull Path file;
	private volatile boolean closed = false;

	private ScreenshotTexture(@NonNull Path file, int maxSize) {
		this(file, () -> {
			try (InputStream in = Files.newInputStream(file)) {
				NativeImage img = NativeImage.read(in);
				return ImageScaler.downscale(img, maxSize);
			} catch (Exception e) {
				return null;
			}
		});
	}

	private ScreenshotTexture(@NonNull Path file, @NonNull NativeImage image, int maxSize) {
		this(file, () -> ImageScaler.downscale(image, maxSize));
	}

	private ScreenshotTexture(@NonNull Path file, @NonNull Supplier<NativeImage> imageSupplier) {
		this.file = file;

		this.imageFuture = CompletableFuture.supplyAsync(
				imageSupplier,
				Util.backgroundExecutor()
		);
	}

	private ScreenshotTexture(@NonNull Path file) {
		this(file, 0);
	}

	public static @NonNull ScreenshotTexture loadSmallThumbnail(@NonNull Path file) {
		return new ScreenshotTexture(file, 128); // 128x72
	}

	public static @NonNull ScreenshotTexture loadThumbnail(@NonNull Path file) {
		return new ScreenshotTexture(file, 512); // 512x288
	}

	public static @NonNull ScreenshotTexture loadThumbnail(@NonNull Path file, @NonNull NativeImage image) {
		return new ScreenshotTexture(file, image, 512); //512x288
	}

	public static @NonNull ScreenshotTexture loadScreenshot(@NonNull Path file) {
		return new ScreenshotTexture(file, 1920); // 1920x1080
	}

	public @NonNull Path getFile() {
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

		NativeImage image;
		try {
			image = imageFuture.join();
		} catch (Exception e) {
			return null;
		}

		if (image == null) return null;

		// Same sampler as the former DynamicTexture (repeat, nearest)
		texture = TextureResources.from2dImage(() -> "screenshot_texture", image);
		this.image = image;

		return texture;
	}

	public boolean isReady() {
		return imageFuture.isDone();
	}

	public boolean isClosed() {
		return closed;
	}

	public void whenReady(@NonNull BiConsumer<NativeImage, Throwable> consumer) {
		imageFuture.whenComplete(consumer);
	}

	public int width() {
		if (getTexture() == null) return 0;
		return image.getWidth();
	}

	public int height() {
		if (getTexture() == null) return 0;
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

		imageFuture.cancel(true);

		if (imageFuture.isDone()) {
			try {
				NativeImage image = imageFuture.join();
				if (image != null) {
					image.close();
				}
			} catch (Exception ignored) {
			}
		}
	}
}