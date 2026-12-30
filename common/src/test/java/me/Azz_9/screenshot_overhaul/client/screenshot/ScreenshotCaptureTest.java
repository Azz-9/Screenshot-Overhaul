package me.Azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import me.Azz_9.screenshot_overhaul.CommonClass;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaCaptureContext;
import me.Azz_9.screenshot_overhaul.client.panorama.PanoramaFaceContext;
import me.Azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.Azz_9.screenshot_overhaul.testing.GameTestSupport;

class ScreenshotCaptureTest extends GameTestSupport {

	private final List<String> events = new ArrayList<>();

	@AfterEach
	void forgetCapture() {
		FutureScreenshotState.reset();
		ScreenshotContext.PANORAMA.remove();
		ScreenshotContext.PANORAMA_FACE.remove();
		ScreenshotContext.capturingPanorama = false;
	}

	private void recordAdvancement() {
		events.add(String.valueOf(ScreenshotContext.ADVANCEMENT.get()));
	}

	private PanoramaCaptureContext panorama() {
		return new PanoramaCaptureContext(screenshotsDir.resolve("pano").toFile());
	}

	// ---------------------------------------------------------------- request

	@Test
	void nothingToHideMeansNothingToWaitFor() {
		ScreenshotCapture.request(() -> events.add("capture"));

		assertEquals(List.of("capture"), events);
		assertFalse(FutureScreenshotState.captureRequested);
	}

	@Test
	void theCaptureWaitsForAFrameWithoutWhatIsHidden() {
		Config.hideChatOnScreenshot.setValue(true);

		ScreenshotContext.runWithAdvancement("mine_diamond", () -> ScreenshotCapture.request(this::recordAdvancement));

		assertEquals(List.of(), events);
		assertTrue(FutureScreenshotState.captureRequested);
		assertTrue(FutureScreenshotState.suppressChat);
		assertFalse(FutureScreenshotState.suppressHud);
		assertFalse(FutureScreenshotState.suppressHand);

		assertNotNull(FutureScreenshotState.pendingCapture);
		FutureScreenshotState.pendingCapture.run();
		assertEquals(List.of("mine_diamond"), events);
	}

	@Test
	void theHudHidesTheChatByItself() {
		Config.hideHudOnScreenshot.setValue(true);
		Config.hideChatOnScreenshot.setValue(true);

		ScreenshotCapture.request(() -> events.add("capture"));

		assertTrue(FutureScreenshotState.suppressHud);
		assertFalse(FutureScreenshotState.suppressChat);
	}

	@Test
	void theFacesOfAPanoramaNeverWait() {
		Config.hideHudOnScreenshot.setValue(true);
		ScreenshotContext.PANORAMA.set(panorama());

		ScreenshotCapture.request(() -> events.add("capture"));

		assertEquals(List.of("capture"), events);
	}

	// ---------------------------------------------------------------- advancements

	private void tick() {
		game.runTasks();
		CommonClass.TICK_SCHEDULER.tick();
	}

	@Test
	void anAdvancementIsCapturedAfterTheDelay() {
		Config.grabScreenshotOnAdvancement.setValue(true);
		Config.advancementScreenshotDelay.setValue(2);

		ScreenshotCapture.onAdvancement(Identifier.withDefaultNamespace("story/mine_diamond"), this::recordAdvancement);
		ScreenshotCapture.onAdvancement(Identifier.withDefaultNamespace("root"), this::recordAdvancement);

		tick();
		assertEquals(List.of(), events);
		tick();
		assertEquals(List.of("mine_diamond", "root"), events, "without the category");
	}

	@Test
	void anAdvancementIsNotCapturedByDefault() {
		ScreenshotCapture.onAdvancement(Identifier.withDefaultNamespace("root"), this::recordAdvancement);
		assertFalse(game.hasTasks());
	}

	// ---------------------------------------------------------------- context

	@Test
	void theSoundIsPlayedOncePerPanorama() {
		assertFalse(ScreenshotCapture.shouldPlaySound());

		Config.screenshotSound.setValue(true);
		assertTrue(ScreenshotCapture.shouldPlaySound());

		PanoramaCaptureContext panorama = panorama();
		ScreenshotContext.runWithPanoramaFace(new PanoramaFaceContext(panorama, 0), () -> assertTrue(ScreenshotCapture.shouldPlaySound()));
		ScreenshotContext.runWithPanoramaFace(new PanoramaFaceContext(panorama, 1), () -> assertFalse(ScreenshotCapture.shouldPlaySound()));
	}

	@Test
	void aCallbackKnowsWhatWasBeingTaken() {
		PanoramaFaceContext face = new PanoramaFaceContext(panorama(), 3);
		List<Consumer<String>> callbacks = new ArrayList<>();
		ScreenshotContext.runWithAdvancement("mine_diamond", () -> callbacks.add(ScreenshotCapture.withCurrentContext(value -> {
			events.add(value);
			recordAdvancement();
		})));
		ScreenshotContext.runWithPanoramaFace(face, () -> callbacks.add(ScreenshotCapture.withCurrentContext(_ ->
				assertSame(face, ScreenshotContext.PANORAMA_FACE.get()))));

		callbacks.forEach(callback -> callback.accept("image"));

		assertEquals(List.of("image", "mine_diamond"), events);
		assertNull(ScreenshotContext.ADVANCEMENT.get());
		assertNull(ScreenshotContext.PANORAMA_FACE.get());
	}

	@Test
	void theLastFileEndsThePanorama() {
		PanoramaCaptureContext panorama = panorama();
		ScreenshotContext.capturingPanorama = true;
		ScreenshotLibrary.states().setHiddenFromMap("a.png", true);
		screenshot("a.png");
		List<Runnable> tasks = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			ScreenshotContext.runWithPanoramaFace(new PanoramaFaceContext(panorama, i), () -> tasks.add(ScreenshotCapture.wrapFileTask(() -> {
				throw new IllegalStateException();
			})));
		}

		for (Runnable task : tasks) {
			assertTrue(ScreenshotContext.capturingPanorama);
			assertThrows(IllegalStateException.class, task::run);
		}

		assertFalse(ScreenshotContext.capturingPanorama, "even when the files could not be written");
		assertNull(ScreenshotContext.PANORAMA_FACE.get());
		ScreenshotStates saved = new ScreenshotStates(screenshotsDir);
		saved.load();
		assertTrue(saved.isHiddenFromMap("a.png"));
	}

	@Test
	void anOrdinaryFileTaskIsNotChanged() {
		Runnable task = this::recordAdvancement;
		assertSame(task, ScreenshotCapture.wrapFileTask(task));
	}

	// ---------------------------------------------------------------- file

	private String resolvedName() {
		return ScreenshotCapture.resolveFile(screenshotsDir).getFileName().toString();
	}

	@Test
	void anAdvancementCanHaveItsOwnFileName() {
		Config.screenshotsFileName.setValue("shot");
		Config.advancementFileName.setValue("got_<advancement>");
		ScreenshotContext.runWithAdvancement("mine_diamond", () -> assertEquals("shot.png", resolvedName()));

		Config.useAdvancementFileName.setValue(true);
		ScreenshotContext.runWithAdvancement("mine_diamond", () -> assertEquals("got_mine_diamond.png", resolvedName()));
		assertEquals("shot.png", resolvedName(), "not for the others");
	}

	private static void write(final File file) {
		try (NativeImage image = new NativeImage(2, 2, true)) {
			ScreenshotCapture.write(image, file);
		} catch (Exception e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void aScreenshotIsWrittenWithItsMetadata() throws Exception {
		File file = new File(ScreenshotCapture.directory(), "dir/a.png");

		write(file);

		assertEquals(screenshotsDir.resolve("dir/a.png"), file.toPath());
		Metadata metadata = MetadataUtils.read(file);
		assertNotNull(metadata.getTimestamp());
		assertNull(metadata.getPanoramaId());
		assertFalse(ScreenshotLibrary.states().isHiddenFromMap(nativePath("dir/a.png")));
		assertTrue(game.hasTasks(), "the preview");
	}

	@Test
	void thePreviewIsOptional() {
		Config.showPreview.setValue(false);
		write(screenshotsDir.resolve("a.png").toFile());
		assertFalse(game.hasTasks());
	}

	@Test
	void aFaceIsWrittenInTheFolderOfItsPanoramaAndHiddenFromTheMap() {
		PanoramaCaptureContext panorama = panorama();

		ScreenshotContext.runWithPanoramaFace(new PanoramaFaceContext(panorama, 1), () -> {
			assertEquals(panorama.panoramaFolder(), ScreenshotCapture.directory());
			write(new File(ScreenshotCapture.directory(), "1.png"));
		});
		assertFalse(game.hasTasks(), "the preview shows the first face only");

		ScreenshotContext.runWithPanoramaFace(new PanoramaFaceContext(panorama, 0), () -> write(new File(ScreenshotCapture.directory(), "0.png")));
		assertTrue(game.hasTasks());

		assertDoesNotThrow(() -> {
			Metadata metadata = MetadataUtils.read(new File(panorama.panoramaFolder(), "1.png"));
			assertEquals(panorama.panoramaId(), metadata.getPanoramaId());
			assertEquals(1, metadata.getPanoramaFace());
		});
		assertTrue(ScreenshotLibrary.states().isHiddenFromMap(nativePath("pano/1.png")));
	}
}
