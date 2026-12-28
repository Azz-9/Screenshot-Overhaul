package me.Azz_9.screenshot_overhaul.client.panorama;


import java.io.File;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public record PanoramaCaptureContext(String panoramaId, AtomicInteger pendingFaces,
									 File panoramaFolder) {
	public PanoramaCaptureContext(File panoramaFolder) {
		this(UUID.randomUUID().toString(), new AtomicInteger(6), panoramaFolder);
	}

}
