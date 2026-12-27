package me.Azz_9.screenshot_overhaul.client.panorama;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.renderer.texture.CubemapTextureProvider;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.ConfigFlexLib;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.texture.DynamicCubeMapTexture;

public class PanoramaHolder {

	public static final @NonNull Identifier PANORAMA_LOCATION = Identifier.withDefaultNamespace("textures/gui/title/background/panorama");
	private static final int[] ORDER = new int[]{1, 3, 5, 4, 0, 2};
	private static final @NonNull AtomicReference<Thread> currentTask = new AtomicReference<>(null);
	private static volatile @Nullable Panorama currentPanorama = null;
	/** Textures created by the mod and registered in the TextureManager, which does not free them itself. Render thread only. */
	private static final @NonNull Map<Identifier, TextureResources> ownedTextures = new HashMap<>();

	public static void resetToDefaultAsync() {
		Thread previous = currentTask.getAndSet(null);
		if (previous != null) previous.interrupt();
		if (currentPanorama == null) return;

		Thread thread = new Thread(() -> {
			try {
				PreloadedCubemapProvider provider = new PreloadedCubemapProvider();

				// Images read off the render thread, like the former CubeMapTexture.loadContents
				TextureContents contents;
				try {
					contents = provider.prepareState(MINECRAFT.getResourceManager(), PANORAMA_LOCATION);
				} catch (IOException e) {
					ScreenshotLogger.error("Failed to load vanilla panorama: {}", e.getMessage());
					return;
				}

				if (Thread.interrupted()) {
					contents.close();
					return;
				}

				MINECRAFT.execute(() -> {
					provider.preloaded = contents;
					// Like vanilla CubeMap.registerTextures: the provider also reloads the panorama with resource packs
					MINECRAFT.getTextureManager().registerProvider(PANORAMA_LOCATION, provider);
					// Create the GPU texture now: the TextureManager would otherwise create it lazily on the
					// first getTexture(), inside CubeMap's render pass, where uploads are forbidden
					MINECRAFT.getTextureManager().getTexture(PANORAMA_LOCATION);
					replaceOwned(PANORAMA_LOCATION, null);
					currentPanorama = null;
					ConfigFlexLib.selectedPanoramaUUID.setValue(Optional.empty());
				});
			} finally {
				currentTask.compareAndSet(Thread.currentThread(), null);
			}
		}, "panorama-reset");

		thread.setDaemon(true);
		currentTask.set(thread);
		thread.start();
	}

	public static void usePanoramaAsync(final @NonNull Panorama panorama) {
		// Interrompt le thread précédent s'il tourne encore
		Thread previous = currentTask.getAndSet(null);
		if (previous != null) previous.interrupt();
		if (isSelected(panorama)) return;

		Thread thread = new Thread(() -> {
			try {
				NativeImage[] images = loadImages(panorama);
				if (images == null) return; // erreur de chargement

				// Vérifie qu'on n'a pas été supplanté pendant le chargement
				if (Thread.interrupted()) {
					closeAll(images, ORDER.length);
					return;
				}

				MINECRAFT.execute(() -> {
					// Dernier check sur le main thread : on est toujours le task courant ?
					register(images, PANORAMA_LOCATION);
					currentPanorama = panorama;
					ConfigFlexLib.selectedPanoramaUUID.setValue(Optional.of(currentPanorama.uuid()));
				});
			} finally {
				// Se retire proprement de la référence (seulement si c'est encore nous)
				currentTask.compareAndSet(Thread.currentThread(), null);
			}
		}, "panorama-loader");

		thread.setDaemon(true);
		currentTask.set(thread);
		thread.start();
	}

	/** Charge les images depuis le disque. Retourne null en cas d'erreur ou d'interruption. */
	public static @Nullable NativeImage[] loadImages(final @NonNull Panorama panorama) {
		NativeImage[] images = new NativeImage[ORDER.length];
		int loaded = 0;
		try {
			for (int i = 0; i < ORDER.length; i++) {
				if (Thread.interrupted()) {
					closeAll(images, loaded);
					return null;
				}

				Screenshot face = panorama.faces()[ORDER[i]];
				if (face == null) {
					ScreenshotLogger.error("Panorama '{}' is missing face {}", panorama.folderName(), ORDER[i]);
					closeAll(images, loaded);
					return null;
				}

				try (InputStream in = Files.newInputStream(face.file().toPath())) {
					images[i] = flipVertical(NativeImage.read(in));
					loaded++;
				} catch (IOException e) {
					ScreenshotLogger.error("Failed to read panorama face {}: {}", ORDER[i], e.getMessage());
					closeAll(images, loaded);
					return null;
				}
			}
			return images;
		} catch (Exception e) {
			ScreenshotLogger.error("Unexpected error loading panorama: {}", e.getMessage());
			closeAll(images, loaded);
			return null;
		}
	}

	/** Libère les NativeImage déjà allouées en cas d'abandon. */
	private static void closeAll(final NativeImage[] images, int count) {
		for (int i = 0; i < count; i++) {
			if (images[i] != null) images[i].close();
		}
	}

	private static @NonNull NativeImage flipVertical(@NonNull NativeImage src) {
		int width = src.getWidth();
		int height = src.getHeight();

		NativeImage flipped = new NativeImage(width, height, false);

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				flipped.setPixel(x, height - 1 - y, src.getPixel(x, y));
			}
		}

		src.close();
		return flipped;
	}

	public static boolean isSelected(final @Nullable Panorama panorama) {
		return Objects.equals(currentPanorama, panorama);
	}

	public static void register(@NonNull NativeImage[] images, @NonNull Identifier location) {
		TextureResources texture = DynamicCubeMapTexture.upload(images);
		MINECRAFT.getTextureManager().registerProvider(
				location,
				new ExternalTextureProvider(texture)
		);
		replaceOwned(location, texture);
	}

	/** Releases the texture registered at this location and frees it if it was created by the mod. */
	public static void release(@NonNull Identifier location) {
		MINECRAFT.getTextureManager().release(location);
		replaceOwned(location, null);
	}

	private static void replaceOwned(@NonNull Identifier location, @Nullable TextureResources texture) {
		TextureResources previous = texture == null ? ownedTextures.remove(location) : ownedTextures.put(location, texture);
		if (previous != null && previous != texture) {
			previous.close();
		}
	}

	/** Vanilla cubemap provider whose first load reuses contents already read on a background thread. */
	private static final class PreloadedCubemapProvider extends CubemapTextureProvider {
		private @Nullable TextureContents preloaded;

		@Override
		public @NonNull TextureContents prepareState(@NonNull ResourceManager resourceManager, @NonNull Identifier identifier) throws IOException {
			TextureContents contents = preloaded;
			if (contents != null) {
				preloaded = null;
				return contents;
			}
			return super.prepareState(resourceManager, identifier);
		}
	}
}
