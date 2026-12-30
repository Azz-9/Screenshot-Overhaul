package me.Azz_9.screenshot_overhaul.client.panorama;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

class PanoramaTest {

	private static final UUID ID = UUID.randomUUID();

	private static Screenshot face(final int index) {
		return new Screenshot(new File("pano", index + ".png"), Metadata.empty(), "pano/" + index + ".png");
	}

	private static Panorama panorama(final Screenshot... faces) {
		return new Panorama(ID, new File("pano"), faces, "pano");
	}

	@Test
	void aPanoramaIsCompleteWithItsSixFaces() {
		Panorama panorama = panorama(face(0), face(1), face(2), face(3), face(4), face(5));

		assertTrue(panorama.isComplete());
		assertEquals(6, panorama.presentFaces().size());
		assertEquals("pano", panorama.folderName());
	}

	@Test
	void theMissingFacesAreSkipped() {
		Panorama panorama = panorama(null, face(1), null, face(3), null, null);

		assertFalse(panorama.isComplete());
		assertEquals(List.of(face(1), face(3)), panorama.presentFaces());
		assertEquals(Optional.of(face(1)), Panorama.firstFace(panorama.faces()));
		assertEquals(Optional.empty(), Panorama.firstFace(new Screenshot[6]));
	}

	@Test
	void twoPanoramasOfTheSameFilesAreEqual() {
		assertEquals(panorama(face(0), null), panorama(face(0), null));
		assertEquals(panorama(face(0), null).hashCode(), panorama(face(0), null).hashCode());
		assertNotEquals(panorama(face(0), null), panorama(null, face(0)));
	}

	@Test
	void theFacesOfACaptureShareTheirCounter() {
		PanoramaCaptureContext capture = new PanoramaCaptureContext(new File("pano"));
		PanoramaFaceContext first = new PanoramaFaceContext(capture, 0);
		PanoramaFaceContext last = new PanoramaFaceContext(capture, 5);

		for (int i = 0; i < 5; i++) assertNotEquals(0, first.pendingFaces().decrementAndGet());
		assertEquals(0, last.pendingFaces().decrementAndGet());
		assertEquals(capture.panoramaId(), last.panoramaId());
		assertEquals(5, last.faceIndex());
	}
}
