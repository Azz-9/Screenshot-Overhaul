package me.Azz_9.screenshot_overhaul.client.recycleBin;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;

/**
 * Something the user deleted at once: a screenshot, or a panorama with all its faces.
 *
 * @param originalPath where it was, relative to the screenshots directory
 * @param images       the images in the bin, at least one; their relative path is the original one
 * @param panorama     the panorama made of the images, or null for a screenshot or when a face is missing
 */
public record RecycleBinItem(
		RecycleBinStorage.@NonNull StoredItem stored,
		@NonNull String name,
		@NonNull String originalPath,
		@NonNull List<Screenshot> images,
		@Nullable Panorama panorama
) {

	public long deletedAt() {
		return stored.info().deletedAt();
	}
}
