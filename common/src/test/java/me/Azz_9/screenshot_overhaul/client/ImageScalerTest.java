package me.Azz_9.screenshot_overhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.platform.NativeImage;

import org.junit.jupiter.api.Test;

class ImageScalerTest {

	private static NativeImage image(final int width, final int height, final int... pixels) {
		NativeImage image = new NativeImage(width, height, true);
		for (int i = 0; i < pixels.length; i++) image.setPixel(i % width, i / width, pixels[i]);
		return image;
	}

	private static void assertScaledSize(final int width, final int height, final int maxSize, final int expectedWidth, final int expectedHeight) {
		try (NativeImage scaled = ImageScaler.downscale(image(width, height), maxSize)) {
			assertEquals(expectedWidth, scaled.getWidth());
			assertEquals(expectedHeight, scaled.getHeight());
		}
	}

	@Test
	void theLargestSideIsLimited() {
		assertScaledSize(160, 90, 80, 80, 45);
		assertScaledSize(90, 160, 80, 45, 80);
		assertScaledSize(1000, 1, 10, 10, 1);
	}

	@Test
	void aSmallImageIsNotEnlarged() {
		assertScaledSize(16, 9, 16, 16, 9);
		try (NativeImage copy = ImageScaler.downscale(image(2, 1, 0xff102030, 0x80405060), 100)) {
			assertEquals(0xff102030, copy.getPixel(0, 0));
			assertEquals(0x80405060, copy.getPixel(1, 0));
		}
	}

	@Test
	void thePixelsAreAveraged() {
		try (NativeImage scaled = ImageScaler.downscale(image(4, 2,
				0xffff0000, 0xff000000, 0xff00ff00, 0xff00ff00,
				0xffff0000, 0xff000000, 0xff00ff00, 0xff00ff00), 2)) {
			assertEquals(0xff7f0000, scaled.getPixel(0, 0));
			assertEquals(0xff00ff00, scaled.getPixel(1, 0));
		}
	}
}
