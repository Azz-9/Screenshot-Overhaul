package me.Azz_9.screenshot_overhaul.client.panorama;


import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;

public record PanoramaFaceContext(
		String panoramaId,
		AtomicInteger pendingFaces,
		File panoramaFolder,
		int faceIndex
) {
	public PanoramaFaceContext(PanoramaCaptureContext ctx, int faceIndex) {
		this(ctx.panoramaId(), ctx.pendingFaces(), ctx.panoramaFolder(), faceIndex);
	}
}
