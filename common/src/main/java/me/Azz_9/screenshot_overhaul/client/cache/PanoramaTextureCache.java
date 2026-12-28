package me.Azz_9.screenshot_overhaul.client.cache;


import java.util.Map;

import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.texture.PanoramaTexture;

public final class PanoramaTextureCache extends AbstractLruTextureCache<Panorama, PanoramaTexture> {
	private static final int MAX_ENTRIES = 16;

	private final Map<Panorama, PanoramaTexture> thumbnailCache = createCache(MAX_ENTRIES);

	private static final PanoramaTextureCache INSTANCE = new PanoramaTextureCache();

	private PanoramaTextureCache() {
	}

	public static PanoramaTexture getThumbnail(Panorama panorama) {
		return INSTANCE.get(INSTANCE.thumbnailCache, panorama, PanoramaTexture::loadThumbnail);
	}

	public static void clearCache() {
		INSTANCE.clear();
	}
}
