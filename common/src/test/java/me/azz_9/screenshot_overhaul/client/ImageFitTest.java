package me.azz_9.screenshot_overhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ImageFitTest {

	@Test
	void anImageOfTheSameProportionsIsWhole() {
		assertEquals(new ImageFit(0, 0, 1920, 1080), ImageFit.cover(1920, 1080, 160, 90));
		assertEquals(new ImageFit(0, 0, 160, 90), ImageFit.contain(1920, 1080, 160, 90));
	}

	@Test
	void coveringABoxCutsTheSidesThatStickOut() {
		assertEquals(new ImageFit(50, 0, 100, 100), ImageFit.cover(200, 100, 10, 10));
		assertEquals(new ImageFit(0, 50, 100, 100), ImageFit.cover(100, 200, 10, 10));
	}

	@Test
	void anImageInsideABoxIsCentered() {
		assertEquals(new ImageFit(0, 25, 100, 50), ImageFit.contain(200, 100, 100, 100));
		assertEquals(new ImageFit(25, 0, 50, 100), ImageFit.contain(100, 200, 100, 100));
		assertEquals(new ImageFit(0, 25, 100, 50), ImageFit.contain(2, 1, 100, 100), "a small image is enlarged");
	}
}
