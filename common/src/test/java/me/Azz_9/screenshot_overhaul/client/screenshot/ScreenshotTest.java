package me.Azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.util.List;

import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

class ScreenshotTest extends GameTestSupport {

	@Test
	void aScreenshotIsKnownByItsFile() {
		Metadata metadata = Metadata.empty();
		metadata.setX(1);

		assertEquals(nativePath("dir/a.png"), screenshot("dir/a.png").pathRelativeToScreenshotDir());
		assertEquals(screenshot("a.png"), screenshot("a.png", metadata));
		assertNotEquals(screenshot("a.png"), screenshot("b.png"));
	}

	@Test
	void theCurrentServerIsRecognized() {
		Metadata metadata = Metadata.empty();
		metadata.setServerIp("example.com");
		Screenshot screenshot = screenshot("a.png", metadata);
		assertFalse(screenshot.hasBeenTakenInTheCurrentWorldOrServer(), "not in a world");
		assertFalse(screenshot("b.png").hasBeenTakenInTheCurrentWorldOrServer(), "not in a world either");

		game.setCurrentServer("example.com");
		assertTrue(screenshot.hasBeenTakenInTheCurrentWorldOrServer());

		game.setCurrentServer("example.org");
		assertFalse(screenshot.hasBeenTakenInTheCurrentWorldOrServer());
	}

	@Test
	void theCaptureWaitsForAFrameOnlyToHideSomething() {
		assertFalse(FutureScreenshotState.shouldRequestScreenshot());

		for (var option : List.of(Config.hideHudOnScreenshot, Config.hideChatOnScreenshot, Config.hideHandOnScreenshot)) {
			option.setValue(true);
			assertTrue(FutureScreenshotState.shouldRequestScreenshot(), option.key());
			option.setValue(false);
		}
	}

	@Test
	void theClipboardGetsAnImage() throws UnsupportedFlavorException {
		BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		CopyScreenshot.TransferableImage content = new CopyScreenshot.TransferableImage(image);

		assertArrayEquals(new DataFlavor[]{DataFlavor.imageFlavor}, content.getTransferDataFlavors());
		assertSame(image, content.getTransferData(DataFlavor.imageFlavor));
		assertThrows(UnsupportedFlavorException.class, () -> content.getTransferData(DataFlavor.stringFlavor));
	}
}
