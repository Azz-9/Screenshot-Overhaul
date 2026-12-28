package me.Azz_9.screenshot_overhaul.client.recycleBin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;

/**
 * The files of the recycle bin. Each deleted item has its own directory, which holds its images and an
 * {@value #INFO_FILE_NAME} file that says where they come from:
 *
 * <pre>
 * screenshots_recycle_bin/
 *     3f0c.../
 *         recycled_item.json
 *         2026-12-28_14.03.22.png
 * </pre>
 *
 * <p>There is no index shared by the items, so several instances of the game can use the same directory. Only the
 * files written here are ever read or deleted: the user may choose a directory that holds something else.</p>
 */
public final class RecycleBinStorage {

	private static final @NonNull String INFO_FILE_NAME = "recycled_item.json";
	private static final @NonNull Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public enum Kind {SCREENSHOT, PANORAMA}

	/** A file to put in the bin. {@code originalPath} is relative to the screenshots directory. */
	public record Source(@NonNull Path file, @NonNull String originalPath, boolean favorite, boolean hiddenFromMap) {
	}

	/** A file in the bin, as written in the info file. {@code originalPath} always uses '/'. */
	public record StoredFile(@NonNull String name, @NonNull String originalPath, boolean favorite,
							 boolean hiddenFromMap) {
	}

	/** The info file. For a panorama, {@code originalPath} is its folder. */
	public record Info(@NonNull Kind kind, @NonNull String originalPath, long deletedAt, boolean favorite,
					   @NonNull List<StoredFile> files) {
	}

	public record StoredItem(@NonNull Path directory, @NonNull Info info) {

		public @NonNull Path pathOf(final @NonNull StoredFile file) {
			return directory.resolve(file.name());
		}
	}

	/**
	 * Where a restored item is now, relative to the screenshots directory.
	 *
	 * @param path  the path of the item: the file of a screenshot, the folder of a panorama
	 * @param files the path of each file
	 */
	public record Restored(@NonNull String path, @NonNull Map<StoredFile, String> files) {
	}

	private final @NonNull Path binDir;
	private final @NonNull Path screenshotsDir;

	public RecycleBinStorage(final @NonNull Path binDir, final @NonNull Path screenshotsDir) {
		this.binDir = binDir;
		this.screenshotsDir = screenshotsDir;
	}

	/** Moves the files in the bin as a single item. When one cannot be moved, those already moved go back. */
	public void recycle(final @NonNull Kind kind, final @NonNull String originalPath, final boolean favorite, final @NonNull List<Source> sources) throws IOException {
		if (sources.isEmpty()) throw new IOException("Nothing to move to the recycle bin");

		Path directory = binDir.resolve(UUID.randomUUID().toString());
		Files.createDirectories(directory);

		List<StoredFile> files = new ArrayList<>();
		Map<Path, Path> moves = new LinkedHashMap<>();
		Set<String> names = new HashSet<>();
		for (Source source : sources) {
			String name = source.file().getFileName().toString();
			// the faces of a panorama may have been moved in different folders
			if (!names.add(name)) {
				name = files.size() + "_" + name;
				names.add(name);
			}
			files.add(new StoredFile(name, toPortable(source.originalPath()), source.favorite(), source.hiddenFromMap()));
			moves.put(source.file(), directory.resolve(name));
		}

		try {
			// written first: whatever happens during the moves, a file in the bin is never an unknown one
			try (Writer writer = Files.newBufferedWriter(directory.resolve(INFO_FILE_NAME))) {
				GSON.toJson(new Info(kind, toPortable(originalPath), System.currentTimeMillis(), favorite, files), writer);
			}
			moveAll(moves);
		} catch (IOException | JsonParseException e) {
			if (moves.values().stream().noneMatch(RecycleBinStorage::exists)) cleanUp(directory);
			throw e;
		}
	}

	/** The items of the bin, in no particular order. What is not an item is ignored. */
	public @NonNull List<StoredItem> list() throws IOException {
		List<StoredItem> items = new ArrayList<>();
		if (!Files.isDirectory(binDir)) return items;

		try (DirectoryStream<Path> directories = Files.newDirectoryStream(binDir, Files::isDirectory)) {
			for (Path directory : directories) {
				Info info = readInfo(directory);
				if (info != null) items.add(new StoredItem(directory, info));
			}
		}
		return items;
	}

	/** Reads the info file of an item and keeps the files that are still there; null when there is nothing to show. */
	private static @Nullable Info readInfo(final @NonNull Path directory) {
		Path infoFile = directory.resolve(INFO_FILE_NAME);
		if (!Files.isRegularFile(infoFile)) return null;

		Info info;
		try (Reader reader = Files.newBufferedReader(infoFile)) {
			info = GSON.fromJson(reader, Info.class);
		} catch (IOException | JsonParseException e) {
			ScreenshotLogger.warn("Could not read {}: {}", infoFile, e.toString());
			return null;
		}
		if (info == null || info.kind() == null || info.originalPath() == null || info.files() == null) return null;

		List<StoredFile> files = info.files().stream()
				.filter(file -> file != null && file.originalPath() != null && isPlainFileName(file.name())
						&& exists(directory.resolve(file.name())))
				.toList();
		if (files.isEmpty()) return null;
		return new Info(info.kind(), info.originalPath(), info.deletedAt(), info.favorite(), files);
	}

	/** A name read from an info file must not lead out of the directory of its item: the file may get deleted. */
	private static boolean isPlainFileName(final @Nullable String name) {
		if (name == null || name.isEmpty() || name.equals(".") || name.equals("..")) return false;
		try {
			return Path.of(name).getNameCount() == 1 && !Path.of(name).isAbsolute() && Path.of(name).getRoot() == null;
		} catch (InvalidPathException _) {
			return false;
		}
	}

	/**
	 * Moves an item back where it was. Nothing is overwritten: a screenshot whose name was taken in the meantime gets
	 * another one, and so does the folder of a panorama.
	 */
	public @NonNull Restored restore(final @NonNull StoredItem item) throws IOException {
		Info info = item.info();
		boolean isPanorama = info.kind() == Kind.PANORAMA;

		Path itemPath = screenshotsDir.resolve(info.originalPath());
		Map<StoredFile, Path> targets = new LinkedHashMap<>();
		for (StoredFile file : info.files()) {
			targets.put(file, screenshotsDir.resolve(file.originalPath()));
		}

		if (targets.values().stream().anyMatch(RecycleBinStorage::exists)) {
			if (isPanorama) {
				// the faces may have been directly in the screenshots directory
				Path folder = info.originalPath().isEmpty() ? screenshotsDir.resolve("panorama") : itemPath;
				itemPath = firstFreePath(folder, false);
				for (StoredFile file : info.files()) targets.put(file, itemPath.resolve(file.name()));
			} else {
				itemPath = firstFreePath(itemPath, true);
				targets.put(info.files().getFirst(), itemPath);
			}
		}

		Map<Path, Path> moves = new LinkedHashMap<>();
		for (Map.Entry<StoredFile, Path> target : targets.entrySet()) {
			Files.createDirectories(target.getValue().getParent());
			moves.put(item.pathOf(target.getKey()), target.getValue());
		}
		moveAll(moves);
		cleanUp(item.directory());

		Map<StoredFile, String> restoredFiles = new LinkedHashMap<>();
		targets.forEach((file, target) -> restoredFiles.put(file, screenshotsDir.relativize(target).toString()));
		return new Restored(screenshotsDir.relativize(itemPath).toString(), restoredFiles);
	}

	/** Deletes an item from the disk. */
	public void delete(final @NonNull StoredItem item) throws IOException {
		for (StoredFile file : item.info().files()) {
			Files.deleteIfExists(item.pathOf(file));
		}
		cleanUp(item.directory());
	}

	/**
	 * Moves each key to its value, one file at a time: a whole directory cannot be moved to another drive. After a
	 * failure, the files already moved go back.
	 */
	private static void moveAll(final @NonNull Map<Path, Path> moves) throws IOException {
		List<Map.Entry<Path, Path>> done = new ArrayList<>();
		try {
			for (Map.Entry<Path, Path> move : moves.entrySet()) {
				Files.move(move.getKey(), move.getValue());
				done.add(move);
			}
		} catch (IOException e) {
			for (Map.Entry<Path, Path> move : done) {
				try {
					Files.move(move.getValue(), move.getKey());
				} catch (IOException rollbackFailure) {
					e.addSuppressed(rollbackFailure);
				}
			}
			throw e;
		}
	}

	/** Removes the directory of an item that has no image left. What remains is harmless, so it cannot fail. */
	private static void cleanUp(final @NonNull Path directory) {
		try {
			Files.deleteIfExists(directory.resolve(INFO_FILE_NAME));
			// not recursive: a file put there by something else stays
			Files.deleteIfExists(directory);
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not clean up {}: {}", directory, e.toString());
		}
	}

	/** {@code path}, or the first of "name (1).png", "name (2).png"... that does not exist. */
	private static @NonNull Path firstFreePath(final @NonNull Path path, final boolean hasExtension) {
		String name = path.getFileName().toString();
		int dot = hasExtension ? name.lastIndexOf('.') : -1;
		String stem = dot > 0 ? name.substring(0, dot) : name;
		String extension = dot > 0 ? name.substring(dot) : "";

		Path candidate = path;
		for (int i = 1; exists(candidate); i++) {
			candidate = path.resolveSibling(stem + " (" + i + ")" + extension);
		}
		return candidate;
	}

	private static boolean exists(final @NonNull Path path) {
		return Files.exists(path, LinkOption.NOFOLLOW_LINKS);
	}

	private static @NonNull String toPortable(final @NonNull String path) {
		return path.replace(File.separatorChar, '/');
	}
}
