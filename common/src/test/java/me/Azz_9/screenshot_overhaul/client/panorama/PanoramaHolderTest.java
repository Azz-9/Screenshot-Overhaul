package me.Azz_9.screenshot_overhaul.client.panorama;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.platform.NativeImage;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import javax.imageio.ImageIO;

import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

class PanoramaHolderTest extends GameTestSupport {

	/** Each face is white at the top, and its index is the blue of its bottom. */
	private Panorama panorama() throws IOException {
		Screenshot[] faces = new Screenshot[6];
		for (int i = 0; i < 6; i++) {
			BufferedImage image = new BufferedImage(1, 2, BufferedImage.TYPE_INT_ARGB);
			image.setRGB(0, 0, 0xffffffff);
			image.setRGB(0, 1, 0xff000000 | i);
			Path file = screenshotsDir.resolve(i + ".png");
			ImageIO.write(image, "png", file.toFile());
			faces[i] = new Screenshot(file.toFile(), Metadata.empty());
		}
		return new Panorama(UUID.randomUUID(), screenshotsDir.toFile(), faces);
	}

	@Test
	void theFacesAreInTheOrderOfACubeMapAndUpsideDown() throws IOException {
		NativeImage[] images = PanoramaHolder.loadImages(panorama());

		assertNotNull(images);
		int[] order = {1, 3, 5, 4, 0, 2};
		for (int i = 0; i < 6; i++) {
			assertEquals(0xff000000 | order[i], images[i].getPixel(0, 0), "face " + i);
			assertEquals(0xffffffff, images[i].getPixel(0, 1), "face " + i);
			images[i].close();
		}
	}

	@Test
	void aPanoramaIsNotLoadedWithoutAllItsFaces() throws IOException {
		Panorama missing = panorama();
		missing.faces()[2] = null;
		assertNull(PanoramaHolder.loadImages(missing));

		Panorama deleted = panorama();
		Files.delete(deleted.faces()[2].file().toPath());
		assertNull(PanoramaHolder.loadImages(deleted));
	}
}
