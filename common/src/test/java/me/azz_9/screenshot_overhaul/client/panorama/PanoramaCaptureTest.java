package me.azz_9.screenshot_overhaul.client.panorama;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

class PanoramaCaptureTest extends GameTestSupport {

	@AfterEach
	void forgetCapture() {
		ScreenshotContext.PANORAMA.remove();
		ScreenshotContext.PANORAMA_FACE.remove();
		ScreenshotContext.capturingPanorama = false;
	}

	@Test
	void thePanoramaGetsItsOwnFolder() throws Exception {
		Config.panoramaFolderName.setValue("pano");
		Files.createDirectory(screenshotsDir.resolve("pano"));

		PanoramaCapture.begin(screenshotsDir.toFile());

		assertTrue(ScreenshotContext.capturingPanorama);
		assertEquals(screenshotsDir.resolve("pano_2").toFile(), ScreenshotContext.PANORAMA.get().panoramaFolder());
	}

	@Test
	void theFacesBelongToThePanorama() {
		PanoramaCapture.beginFace(0);
		assertNull(ScreenshotContext.PANORAMA_FACE.get(), "no panorama");

		PanoramaCapture.begin(screenshotsDir.toFile());
		PanoramaCapture.beginFace(4);

		PanoramaFaceContext face = ScreenshotContext.PANORAMA_FACE.get();
		assertEquals(4, face.faceIndex());
		assertEquals(ScreenshotContext.PANORAMA.get().panoramaId(), face.panoramaId());
	}

	@Test
	void theMessageOpensTheFolder() {
		PanoramaCapture.begin(screenshotsDir.toFile());
		File folder = ScreenshotContext.PANORAMA.get().panoramaFolder();

		Component message = PanoramaCapture.end(Component.translatable("screenshot.success", "file"));

		TranslatableContents contents = assertInstanceOf(TranslatableContents.class, message.getContents());
		assertEquals("screenshot_overhaul.panorama.success", contents.getKey());
		Component link = assertInstanceOf(Component.class, contents.getArgs()[0]);
		assertEquals(folder.getName(), link.getString());
		assertEquals(new ClickEvent.OpenFile(folder), link.getStyle().getClickEvent());
		assertNull(ScreenshotContext.PANORAMA.get());
	}

	@Test
	void theOtherMessagesAreKept() {
		Component success = Component.translatable("screenshot.success", "file");
		assertSame(success, PanoramaCapture.end(success), "no panorama");

		PanoramaCapture.begin(screenshotsDir.toFile());
		Component failure = Component.translatable("screenshot.failure", "error");
		assertSame(failure, PanoramaCapture.end(failure));
	}
}
