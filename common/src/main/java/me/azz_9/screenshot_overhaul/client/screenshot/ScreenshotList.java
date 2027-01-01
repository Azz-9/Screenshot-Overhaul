package me.azz_9.screenshot_overhaul.client.screenshot;

import static me.azz_9.screenshot_overhaul.client.panorama.Panorama.firstFace;

import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import me.azz_9.screenshot_overhaul.ScreenshotLogger;
import me.azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.azz_9.screenshot_overhaul.utils.PathUtils;

/**
 * The images of a directory and of its subdirectories, read in the background, then kept up to date by watching it. The
 * panoramas are deduced from them.
 */
public final class ScreenshotList {
	private static final List<String> ACCEPTED_SCREENSHOT_FILE_EXTENSIONS = List.of(".png");
	private static final int MAX_READ_ATTEMPTS = 10;
	private static final int READ_DELAY_MS = 50;

	private final Supplier<Path> directory;
	private final Supplier<Path> recycleBinDirectory;
	private final Executor renderThread;
	private final Runnable onAnyChange;

	private final List<Screenshot> screenshots = new ArrayList<>();
	private final Object lock = new Object();

	private volatile boolean loaded = false;
	private volatile boolean loading = false;

	private final List<Runnable> pendingLoadCallbacks = new ArrayList<>();
	private @Nullable Consumer<List<Screenshot>> onChangeListener = null;

	private final Map<WatchKey, Path> watchedDirs = new HashMap<>();
	private @Nullable WatchService currentWatcher;
	private @Nullable Thread currentWatchThread;
	private boolean stopped = false;

	/**
	 * The directories are asked for each time they are read, call {@link #onDirectoryChanged} when one is another.
	 *
	 * @param recycleBinDirectory skipped if it is inside the directory
	 * @param renderThread        runs what the list calls back from its own threads
	 * @param onAnyChange         called when a file was added or removed, besides the listener
	 */
	public ScreenshotList(
			final Supplier<Path> directory,
			final Supplier<Path> recycleBinDirectory,
			final Executor renderThread,
			final Runnable onAnyChange
	) {
		this.directory = directory;
		this.recycleBinDirectory = recycleBinDirectory;
		this.renderThread = renderThread;
		this.onAnyChange = onAnyChange;
	}

	public void loadAsync() {
		synchronized (lock) {
			if (loading || loaded) return;
			loading = true;
		}
		runAsync("screenshot-loader", this::startWatchService);
	}

	public void reloadAsync() {
		synchronized (lock) {
			if (!loaded) return;
			loaded = false;
		}
		runAsync("screenshot-reloader", null);
	}

	private void runAsync(String threadName, @Nullable Runnable onComplete) {
		Thread thread = new Thread(() -> {
			List<Screenshot> result = new ArrayList<>();
			try {
				walkFollowingLinks(directory.get(), dir -> {
				}, path -> {
					if (!isScreenshot(path)) return;

					File file = path.toFile();
					Metadata metadata;
					try {
						metadata = MetadataUtils.read(file);
					} catch (Exception e) {
						metadata = Metadata.empty();
					}
					result.add(new Screenshot(file, metadata));
				});
			} catch (IOException e) {
				ScreenshotLogger.warn("Could not load screenshots: {}", e.getMessage());
			}

			synchronized (lock) {
				screenshots.clear();
				screenshots.addAll(result);
				loaded = true;
			}

			runPendingCallbacks();
			if (onComplete != null) onComplete.run();
		}, threadName);
		thread.setDaemon(true);
		thread.start();
	}

	public void whenScreenshotsLoaded(Consumer<List<Screenshot>> onLoaded) {
		whenLoadedInternal(onLoaded, this::getScreenshots);
	}

	public void whenPanoramasLoaded(Consumer<List<Panorama>> onLoaded) {
		whenLoadedInternal(onLoaded, this::getPanoramas);
	}

	private <T> void whenLoadedInternal(Consumer<T> onLoaded, Supplier<T> supplier) {
		synchronized (lock) {
			if (loaded) {
				onLoaded.accept(supplier.get());
			} else {
				pendingLoadCallbacks.add(() -> onLoaded.accept(supplier.get()));
			}
		}
	}

	private void runPendingCallbacks() {
		List<Runnable> callbacks;

		synchronized (lock) {
			callbacks = new ArrayList<>(pendingLoadCallbacks);
			pendingLoadCallbacks.clear();
		}

		renderThread.execute(() -> callbacks.forEach(Runnable::run));
	}

	public List<Screenshot> getScreenshots() {
		synchronized (lock) {
			if (!loaded) return Collections.emptyList();
			return List.copyOf(screenshots);
		}
	}

	/**
	 * Retourne la liste des panoramas déduits des métadonnées, triés par date de la face 0
	 * (ou à défaut la première face présente), du plus récent au plus ancien.
	 */
	public List<Panorama> getPanoramas() {
		synchronized (lock) {
			if (!loaded) return Collections.emptyList();

			Map<UUID, @Nullable Screenshot[]> groups = new LinkedHashMap<>();

			for (Screenshot screenshot : screenshots) {
				String rawId = screenshot.getMetadata().getPanoramaId();
				Integer face = screenshot.getMetadata().getPanoramaFace();
				if (rawId == null || face == null) continue;

				UUID id;
				try {
					id = UUID.fromString(rawId);
				} catch (IllegalArgumentException e) {
					continue; // métadonnée corrompue
				}

				if (face < 0 || face > 5) continue;

				groups.computeIfAbsent(id, k -> new Screenshot[6])[face] = screenshot;
			}

			return groups.entrySet().stream()
					.filter(e -> firstFace(e.getValue()).isPresent())
					.map(e -> {
						@Nullable Screenshot[] faces = e.getValue();
						File folder = firstFace(faces)
								.map(s -> s.file().getParentFile())
								.orElseThrow();
						return new Panorama(e.getKey(), folder, faces);
					})
					.sorted(Comparator.comparing(
							p -> firstFace(p.faces()).map(s -> s.file().lastModified()).orElse(0L),
							Comparator.reverseOrder()
					))
					.collect(Collectors.toCollection(ArrayList::new));
		}
	}

	public void setOnChangeListener(Consumer<List<Screenshot>> listener) {
		synchronized (lock) {
			onChangeListener = listener;
		}
	}

	public boolean isLoaded() {
		return loaded;
	}

	private void notifyChange() {
		Consumer<List<Screenshot>> listener;
		List<Screenshot> snapshot;
		synchronized (lock) {
			listener = onChangeListener;
			snapshot = List.copyOf(screenshots);
		}
		if (listener != null) {
			renderThread.execute(() -> {
				listener.accept(snapshot);
			});
		}
		renderThread.execute(onAnyChange);
	}

	public void onDirectoryChanged() {
		synchronized (lock) {
			if (!loaded) return;
			loaded = false;
			stopWatchService();
		}

		runAsync("screenshot-loader", this::startWatchService);
	}

	/** The list does not change by itself anymore. */
	void stopWatching() {
		synchronized (lock) {
			stopped = true;
			stopWatchService();
		}
	}

	private void stopWatchService() {
		if (currentWatchThread != null) {
			currentWatchThread.interrupt();
			currentWatchThread = null;
		}
		try {
			if (currentWatcher != null) {
				currentWatcher.close();
				currentWatcher = null;
			}
		} catch (IOException ignored) {
		}
		watchedDirs.clear();
	}

	private void startWatchService() {
		try {
			// the thread keeps its own watcher: the field may already hold the one of the next directory
			WatchService watcher = FileSystems.getDefault().newWatchService();
			synchronized (lock) {
				if (stopped) {
					watcher.close();
					return;
				}
				currentWatcher = watcher;
			}

			watchTree(watcher, directory.get());

			Thread watchThread = new Thread(() -> watch(watcher), "screenshot-watcher");
			watchThread.setDaemon(true);
			synchronized (lock) {
				currentWatchThread = watchThread;
			}
			watchThread.start();

		} catch (IOException e) {
			ScreenshotLogger.warn("Could not initialize watch service: {}", e.getMessage());
		}
	}

	/** Follows the changes until {@code watcher} is closed. */
	private void watch(WatchService watcher) {
		try (watcher) {
			while (true) handleKey(watcher, watcher.take());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (ClosedWatchServiceException _) {
			// closed by stopWatchService
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not close the watch service: {}", e.getMessage());
		}
	}

	private void handleKey(WatchService watcher, WatchKey key) {
		Path dir;
		synchronized (lock) {
			dir = watchedDirs.get(key);
		}
		// if it is not known yet, the reset gives its events again
		if (dir != null) {
			List<WatchEvent<?>> events = key.pollEvents();
			if (events.stream().anyMatch(event -> event.kind() == StandardWatchEventKinds.OVERFLOW)) {
				if (rescan(watcher, dir)) notifyChange();
			} else {
				for (WatchEvent<?> event : events) {
					if (handleEvent(watcher, event.kind(), dir.resolve((Path) event.context()))) notifyChange();
				}
			}
		}

		if (!key.reset()) {
			synchronized (lock) {
				watchedDirs.remove(key);
			}
		}
	}

	/**
	 * @return true if the list may have changed
	 */
	private boolean handleEvent(WatchService watcher, WatchEvent.Kind<?> kind, Path path) {
		if (kind == StandardWatchEventKinds.ENTRY_CREATE) {
			if (Files.isDirectory(path)) return watchNewDirectory(watcher, path);
			return isScreenshot(path) && addScreenshot(watcher, path);
		}

		synchronized (lock) {
			watchedDirs.values().removeIf(dir -> dir.startsWith(path));
			screenshots.removeIf(screenshot -> screenshot.file().toPath().startsWith(path));
		}
		return true;
	}

	/**
	 * Compares the list with what {@code directory} holds: when too many files change at once, the system gives up telling
	 * which ones.
	 *
	 * @return true if the list changed
	 */
	private boolean rescan(WatchService watcher, Path directory) {
		Set<Path> files = watchTree(watcher, directory);

		boolean changed;
		Set<File> known;
		synchronized (lock) {
			if (watcher != currentWatcher) return false;
			changed = screenshots.removeIf(screenshot -> {
				Path path = screenshot.file().toPath();
				return path.startsWith(directory) && !files.contains(path) && !Files.exists(path);
			});
			known = screenshots.stream().map(Screenshot::file).collect(Collectors.toSet());
		}

		for (Path path : files) {
			File file = path.toFile();
			if (known.contains(file) || !isScreenshot(path)) continue;

			Metadata metadata;
			try {
				// without the delay of the retries: there are many files, most of them fully written
				metadata = MetadataUtils.read(file);
			} catch (Exception e) {
				metadata = readMetadataWithRetry(file);
			}
			changed |= add(watcher, new Screenshot(file, metadata));
		}
		return changed;
	}

	/**
	 * Walks the tree under {@code root}, following symbolic links (including {@code root} itself).
	 * The visited paths keep the link path as prefix, so they can be relativized against {@code root}.
	 * Unreadable entries and link cycles are logged and skipped. So is the recycle bin, which the user may have put
	 * inside the screenshots directory.
	 */
	private void walkFollowingLinks(Path root, Consumer<Path> onDirectory, Consumer<Path> onFile) throws IOException {
		Path recycleBin = recycleBinDirectory.get();
		Files.walkFileTree(root, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
				if (PathUtils.isSameDirectory(dir, recycleBin)) return FileVisitResult.SKIP_SUBTREE;
				onDirectory.accept(dir);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
				onFile.accept(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFileFailed(Path file, IOException e) {
				ScreenshotLogger.warn("Could not visit {}: {}", file, e.toString());
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult postVisitDirectory(Path dir, @Nullable IOException e) {
				if (e != null) ScreenshotLogger.warn("Could not read directory {}: {}", dir, e.toString());
				return FileVisitResult.CONTINUE;
			}
		});
	}

	/**
	 * Watches a newly created directory and everything already inside it: subdirectories and screenshots
	 * may have been created before the directory could be registered, so no event will be sent for them.
	 *
	 * @return true if at least one screenshot was added
	 */
	private boolean watchNewDirectory(WatchService watcher, Path directory) {
		boolean added = false;
		for (Path file : watchTree(watcher, directory)) {
			if (isScreenshot(file)) added |= addScreenshot(watcher, file);
		}
		return added;
	}

	/**
	 * Watches {@code directory} and its subdirectories.
	 *
	 * @return the files in them
	 */
	private Set<Path> watchTree(WatchService watcher, Path directory) {
		Set<Path> directories = new HashSet<>();
		Set<Path> files = new LinkedHashSet<>();
		try {
			// The walk opens a directory before giving it to us: what is created between that moment and its registration
			// is neither listed nor announced by an event. So walk again until every directory was watched beforehand.
			int watched;
			do {
				watched = directories.size();
				walkFollowingLinks(directory, dir -> {
					if (!directories.add(dir)) return;
					try {
						registerDirectory(watcher, dir);
					} catch (IOException e) {
						ScreenshotLogger.warn("Could not watch directory {}: {}", dir, e.getMessage());
					}
				}, files::add);
			} while (directories.size() > watched);
		} catch (IOException e) {
			ScreenshotLogger.warn("Could not read directory {}: {}", directory, e.getMessage());
		}
		return files;
	}

	/**
	 * @return false if the screenshot was already in the list
	 */
	private boolean addScreenshot(WatchService watcher, Path path) {
		File file = path.toFile();
		// a file can be reported both by the directory walk and by its own creation event
		synchronized (lock) {
			if (contains(file)) return false;
		}
		return add(watcher, new Screenshot(file, readMetadataWithRetry(file)));
	}

	/**
	 * @return false if the screenshot was already in the list, or if the list is now the one of another directory
	 */
	private boolean add(WatchService watcher, Screenshot screenshot) {
		synchronized (lock) {
			if (watcher != currentWatcher || contains(screenshot.file())) return false;
			return screenshots.add(screenshot);
		}
	}

	private boolean contains(File file) {
		return screenshots.stream().anyMatch(screenshot -> screenshot.file().equals(file));
	}

	private void registerDirectory(WatchService watcher, Path dir) throws IOException {
		WatchKey key = dir.register(watcher,
				StandardWatchEventKinds.ENTRY_CREATE,
				StandardWatchEventKinds.ENTRY_DELETE
		);
		synchronized (lock) {
			watchedDirs.put(key, dir);
		}
	}

	private static Metadata readMetadataWithRetry(File file) {
		for (int i = 0; i < MAX_READ_ATTEMPTS; i++) {
			try {
				// Check if the file is fully written by comparing its size on two read
				long sizeBefore = file.length();
				Thread.sleep(READ_DELAY_MS);
				long sizeAfter = file.length();

				if (sizeAfter == 0 || sizeBefore != sizeAfter) continue;

				return MetadataUtils.read(file);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			} catch (Exception e) {
				// File not readable yet, retry
			}
		}

		return Metadata.empty();
	}

	private static boolean isScreenshot(Path path) {
		File file = path.toFile();
		String name = path.getFileName().toString().toLowerCase();
		return file.exists() && file.isFile() && ACCEPTED_SCREENSHOT_FILE_EXTENSIONS.stream().anyMatch(name::endsWith);
	}
}
