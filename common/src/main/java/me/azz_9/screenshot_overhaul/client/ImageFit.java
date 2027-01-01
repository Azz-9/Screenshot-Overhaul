package me.azz_9.screenshot_overhaul.client;

/** A rectangle that makes an image fit in a box without changing its proportions. */
record ImageFit(int x, int y, int width, int height) {

	/** The part of the image to draw, from its center, so that it covers the whole box. */
	static ImageFit cover(final int imageWidth, final int imageHeight, final int boxWidth, final int boxHeight) {
		float boxRatio = boxWidth / (float) boxHeight;

		if (isWider(imageWidth, imageHeight, boxRatio)) {
			int width = (int) (imageHeight * boxRatio);
			return new ImageFit((imageWidth - width) / 2, 0, width, imageHeight);
		}
		int height = (int) (imageWidth / boxRatio);
		return new ImageFit(0, (imageHeight - height) / 2, imageWidth, height);
	}

	/** The part of the box to draw in, at its center, so that the whole image is visible. */
	static ImageFit contain(final int imageWidth, final int imageHeight, final int boxWidth, final int boxHeight) {
		float imageRatio = imageWidth / (float) imageHeight;

		int width = boxWidth;
		int height = boxHeight;
		if (isWider(imageWidth, imageHeight, boxWidth / (float) boxHeight)) {
			height = Math.round(boxWidth / imageRatio);
		} else {
			width = Math.round(boxHeight * imageRatio);
		}
		return new ImageFit((boxWidth - width) / 2, (boxHeight - height) / 2, width, height);
	}

	private static boolean isWider(final int imageWidth, final int imageHeight, final float boxRatio) {
		return imageWidth / (float) imageHeight > boxRatio;
	}
}
