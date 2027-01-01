package me.azz_9.screenshot_overhaul.client.panorama;

import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.*;

import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.screenshot.Screenshot;

/**
 * Représente un panorama complet ou partiel : 6 faces identifiées par le même UUID.
 * Les faces sont indexées 0-5 ; une face absente est null.
 */
public record Panorama(UUID uuid, File folder, @Nullable Screenshot[] faces,
					   String pathRelativeToScreenshotDir) {

	public Panorama(UUID id, File folder, @Nullable Screenshot[] faces) {
		this(id, folder, faces, Config.getAbsoluteScreenshotsDir().relativize(folder.toPath()).toString());
	}


	/**
	 * @return true si les 6 faces sont présentes
	 */
	public boolean isComplete() {
		for (Screenshot face : faces) {
			if (face == null) return false;
		}
		return true;
	}

	/**
	 * @return les faces non-null, dans l'ordre
	 */
	public List<Screenshot> presentFaces() {
		List<Screenshot> result = new ArrayList<>();
		for (Screenshot face : faces) {
			if (face != null) result.add(face);
		}
		return result;
	}

	public String folderName() {
		return folder.getName();
	}

	public static Optional<Screenshot> firstFace(@Nullable Screenshot[] faces) {
		for (Screenshot face : faces) {
			if (face != null) return Optional.of(face);
		}
		return Optional.empty();
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof Panorama panorama)) return false;
		return Objects.equals(uuid, panorama.uuid) && Objects.equals(folder, panorama.folder) && Objects.deepEquals(faces, panorama.faces);
	}

	@Override
	public int hashCode() {
		return Objects.hash(uuid, folder, Arrays.hashCode(faces));
	}
}
