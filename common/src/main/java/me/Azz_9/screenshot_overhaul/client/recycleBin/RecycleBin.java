package me.Azz_9.screenshot_overhaul.client.recycleBin;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Kind;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Restored;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.Source;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.StoredFile;
import me.Azz_9.screenshot_overhaul.client.recycleBin.RecycleBinStorage.StoredItem;
import me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot;
import me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotManager;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;

/**
 * The deleted screenshots and panoramas, kept until the user deletes them for good. Everything here reads or moves
 * files, possibly from one drive to another: do not call it from the render thread.
 */
public final class RecycleBin {

	private RecycleBin() {
	}

	private static @NonNull RecycleBinStorage storage() {
		return new RecycleBinStorage(Config.getAbsoluteRecycleBinDir(), Config.getAbsoluteScreenshotsDir());
	}

	private static @NonNull Source toSource(final @NonNull Screenshot screenshot) {
		String path = screenshot.pathRelativeToScreenshotDir();
		return new Source(screenshot.file().toPath(), path, ScreenshotManager.isFavorite(path), ScreenshotManager.isHiddenFromMap(path));
	}

	/** Moves {@code screenshot} to the bin; false when it could not be moved, it is then still at its place. */
	public static boolean recycle(final @NonNull Screenshot screenshot) {
		String path = screenshot.pathRelativeToScreenshotDir();
		try {
			storage().recycle(Kind.SCREENSHOT, path, false, List.of(toSource(screenshot)));
			ScreenshotManager.remove(path);
			ScreenshotLogger.info("Screenshot {} was moved to the recycle bin.", path);
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not move screenshot {} to the recycle bin", path, e);
			return false;
		}
	}

	/** Moves the faces of {@code panorama} to the bin, as a single item. */
	public static boolean recycle(final @NonNull Panorama panorama) {
		String path = panorama.pathRelativeToScreenshotDir();
		try {
			List<Source> faces = panorama.presentFaces().stream().map(RecycleBin::toSource).toList();
			storage().recycle(Kind.PANORAMA, path, ScreenshotManager.isFavorite(path), faces);
		} catch (Exception e) {
			ScreenshotLogger.error("Could not move panorama {} to the recycle bin", path, e);
			return false;
		}

		removeStates(panorama);
		deleteFolderIfEmpty(panorama.folder().toPath());
		ScreenshotLogger.info("Panorama {} was moved to the recycle bin.", path);
		return true;
	}

	private static void removeStates(final @NonNull Panorama panorama) {
		for (Screenshot face : panorama.presentFaces()) {
			ScreenshotManager.remove(face.pathRelativeToScreenshotDir());
		}
		ScreenshotManager.remove(panorama.pathRelativeToScreenshotDir());
	}

	private static void deleteFolderIfEmpty(final @NonNull Path folder) {
		if (PathUtils.isSameDirectory(folder, Config.getAbsoluteScreenshotsDir())) return;
		try {
			Files.delete(folder);
		} catch (DirectoryNotEmptyException _) {
			// the user keeps something else in it
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not delete the folder of the panorama: {}", e.toString());
		}
	}

	public static @NonNull List<RecycleBinItem> load() {
		List<RecycleBinItem> items = new ArrayList<>();
		try {
			for (StoredItem stored : storage().list()) {
				try {
					items.add(toItem(stored));
				} catch (InvalidPathException e) {
					ScreenshotLogger.warn("Ignoring an item of the recycle bin: {}", e.toString());
				}
			}
		} catch (Exception e) {
			ScreenshotLogger.error("Could not read the recycle bin", e);
		}
		return items;
	}

	private static @NonNull RecycleBinItem toItem(final @NonNull StoredItem stored) {
		List<Screenshot> images = new ArrayList<>();
		for (StoredFile file : stored.info().files()) {
			File image = stored.pathOf(file).toFile();
			Metadata metadata;
			try {
				metadata = MetadataUtils.read(image);
			} catch (Exception e) {
				metadata = Metadata.empty();
			}
			images.add(new Screenshot(image, metadata, toNative(file.originalPath())));
		}

		String originalPath = toNative(stored.info().originalPath());
		Path fileName = Path.of(originalPath).getFileName();
		String name = fileName == null || fileName.toString().isEmpty() ? images.getFirst().file().getName() : fileName.toString();
		return new RecycleBinItem(stored, name, originalPath, images, toPanorama(stored, originalPath, images));
	}

	private static @Nullable Panorama toPanorama(final @NonNull StoredItem stored, final @NonNull String originalPath, final @NonNull List<Screenshot> images) {
		if (stored.info().kind() != Kind.PANORAMA) return null;

		Screenshot[] faces = new Screenshot[6];
		for (Screenshot image : images) {
			Integer face = image.getMetadata().getPanoramaFace();
			if (face != null && face >= 0 && face < faces.length) faces[face] = image;
		}
		// the id only makes it different from the others
		UUID id = UUID.nameUUIDFromBytes(stored.directory().toString().getBytes());
		Panorama panorama = new Panorama(id, stored.directory().toFile(), faces, originalPath);
		return panorama.isComplete() ? panorama : null;
	}

	/** Puts {@code item} back in the screenshots directory; the list of the screenshots sees the new files by itself. */
	public static boolean restore(final @NonNull RecycleBinItem item) {
		try {
			Restored restored = storage().restore(item.stored());
			MINECRAFT.execute(() -> {
				if (item.stored().info().favorite()) ScreenshotManager.setFavorite(restored.path(), true);
				restored.files().forEach((file, path) -> {
					if (file.favorite()) ScreenshotManager.setFavorite(path, true);
					if (file.hiddenFromMap()) ScreenshotManager.setHiddenFromMap(path, true);
				});
			});
			ScreenshotLogger.info("{} was restored from the recycle bin as {}.", item.originalPath(), restored.path());
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not restore {} from the recycle bin", item.originalPath(), e);
			return false;
		}
	}

	public static boolean deletePermanently(final @NonNull RecycleBinItem item) {
		try {
			storage().delete(item.stored());
			ScreenshotLogger.info("{} was permanently deleted.", item.originalPath());
			return true;
		} catch (Exception e) {
			ScreenshotLogger.error("Could not permanently delete {}", item.originalPath(), e);
			return false;
		}
	}

	/** The info files use '/', the paths of the mod the separator of the system. */
	private static @NonNull String toNative(final @NonNull String path) {
		return path.replace('/', File.separatorChar);
	}
}
