package me.Azz_9.screenshot_overhaul.client.screenshot;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.Azz_9.screenshot_overhaul.client.panorama.Panorama.firstFace;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.client.metadata.Metadata;
import me.Azz_9.screenshot_overhaul.client.metadata.MetadataUtils;
import me.Azz_9.screenshot_overhaul.client.panorama.Panorama;
import me.Azz_9.screenshot_overhaul.compat.journeyMap.JourneyMapIntegration;
import me.Azz_9.screenshot_overhaul.utils.PathUtils;
import me.azz_9.flex_lib.platform.FlexMods;

public class ScreenshotList {
	private static final @NonNull List<String> ACCEPTED_SCREENSHOT_FILE_EXTENSIONS = List.of(".png");
	private static final int MAX_READ_ATTEMPTS = 10;
	private static final int READ_DELAY_MS = 50;

	private static final @NonNull List<Screenshot> screenshots = new ArrayList<>();
	private static final @NonNull Object lock = new Object();

	private static volatile boolean loaded = false;
	private static volatile boolean loading = false;

	private static final @NonNull List<Runnable> pendingLoadCallbacks = new ArrayList<>();
	private static @Nullable Consumer<List<Screenshot>> onChangeListener = null;

	private static final @NonNull Map<WatchKey, Path> watchedDirs = new HashMap<>();
	private static @Nullable WatchService currentWatcher;
	private static @Nullable Thread currentWatchThread;


	private ScreenshotList() {
	}

	public static void loadAsync() {
		synchronized (lock) {
			if (loading || loaded) return;
			loading = true;
		}
		runAsync("screenshot-loader", ScreenshotList::startWatchService);
	}

	public static void reloadAsync() {
		synchronized (lock) {
			if (!loaded) return;
			loaded = false;
		}
		runAsync("screenshot-reloader", null);
	}

	private static void runAsync(@NonNull String threadName, @Nullable Runnable onComplete) {
		Thread thread = new Thread(() -> {
			List<Screenshot> result = new ArrayList<>();
			try {
				walkFollowingLinks(Config.getAbsoluteScreenshotsDir(), dir -> {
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

	public static void whenScreenshotsLoaded(@NonNull Consumer<List<Screenshot>> onLoaded) {
		whenLoadedInternal(onLoaded, ScreenshotList::getScreenshots);
	}

	public static void whenPanoramasLoaded(@NonNull Consumer<List<Panorama>> onLoaded) {
		whenLoadedInternal(onLoaded, ScreenshotList::getPanoramas);
	}

	private static <T> void whenLoadedInternal(@NonNull Consumer<T> onLoaded, @NonNull Supplier<T> supplier) {
		synchronized (lock) {
			if (loaded) {
				onLoaded.accept(supplier.get());
			} else {
				pendingLoadCallbacks.add(() -> onLoaded.accept(supplier.get()));
			}
		}
	}

	private static void runPendingCallbacks() {
		List<Runnable> callbacks;

		synchronized (lock) {
			callbacks = new ArrayList<>(pendingLoadCallbacks);
			pendingLoadCallbacks.clear();
		}

		MINECRAFT.execute(() -> callbacks.forEach(Runnable::run));
	}

	public static @NonNull List<Screenshot> getScreenshots() {
		synchronized (lock) {
			if (!loaded) return Collections.emptyList();
			return List.copyOf(screenshots);
		}
	}

	/**
	 * Retourne la liste des panoramas déduits des métadonnées, triés par date de la face 0
	 * (ou à défaut la première face présente), du plus récent au plus ancien.
	 */
	public static @NonNull List<Panorama> getPanoramas() {
		synchronized (lock) {
			if (!loaded) return Collections.emptyList();

			Map<UUID, Screenshot[]> groups = new LinkedHashMap<>();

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
						Screenshot[] faces = e.getValue();
						File folder = firstFace(faces)
								.map(s -> s.file().getParentFile())
								.orElse(null);
						return new Panorama(e.getKey(), folder, faces);
					})
					.sorted(Comparator.comparing(
							p -> firstFace(p.faces()).map(s -> s.file().lastModified()).orElse(0L),
							Comparator.reverseOrder()
					))
					.collect(Collectors.toCollection(ArrayList::new));
		}
	}

	public static void setOnChangeListener(@NonNull Consumer<List<Screenshot>> listener) {
		synchronized (lock) {
			onChangeListener = listener;
		}
	}

	public static boolean isLoaded() {
		return loaded;
	}

	private static void notifyChange() {
		Consumer<List<Screenshot>> listener;
		List<Screenshot> snapshot;
		synchronized (lock) {
			listener = onChangeListener;
			snapshot = List.copyOf(screenshots);
		}
		if (listener != null) {
			MINECRAFT.execute(() -> {
				listener.accept(snapshot);
			});
		}
		if (FlexMods.isJourneyMapLoaded()) {
			MINECRAFT.execute(JourneyMapIntegration::onScreenshotListChange);
		}
	}

	public static void onScreenshotDirectoryChanged() {
		synchronized (lock) {
			if (!loaded) return;
			loaded = false;
			stopWatchService();
		}

		runAsync("screenshot-loader", ScreenshotList::startWatchService);
	}

	private static void stopWatchService() {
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

	private static void startWatchService() {
		try {
			// the thread keeps its own watcher: the field may already hold the one of the next directory
			WatchService watcher = FileSystems.getDefault().newWatchService();
			synchronized (lock) {
				currentWatcher = watcher;
			}

			Path root = Config.getAbsoluteScreenshotsDir();

			walkFollowingLinks(root, dir -> {
				try {
					registerDirectory(watcher, dir);
				} catch (IOException e) {
					ScreenshotLogger.warn("Could not watch directory {}: {}", dir, e.getMessage());
				}
			}, file -> {
			});

			Thread watchThread = new Thread(() -> {
				try {
					while (true) {
						WatchKey key = watcher.take();
						Path dir;
						synchronized (lock) {
							dir = watchedDirs.get(key);
						}
						if (dir == null) {
							boolean valid = key.reset();
							if (!valid) {
								synchronized (lock) {
									watchedDirs.remove(key);
								}
							}
							continue;
						}

						for (WatchEvent<?> event : key.pollEvents()) {
							Path changed = (Path) event.context();
							Path fullPath = dir.resolve(changed);

							if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE) {
								if (Files.isDirectory(fullPath)) {
									if (!watchNewDirectory(watcher, fullPath)) continue;
								} else {
									if (!isScreenshot(fullPath) || !addScreenshot(fullPath)) continue;
								}
							} else if (event.kind() == StandardWatchEventKinds.ENTRY_DELETE) {
								synchronized (lock) {
									watchedDirs.entrySet().removeIf(entry ->
											entry.getValue().startsWith(fullPath)
									);
									screenshots.removeIf(screenshot ->
											screenshot.file().toPath().startsWith(fullPath)
									);
								}
							}

							notifyChange();
						}

						key.reset();
					}
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				} catch (ClosedWatchServiceException ignored) {
					// closed by stopWatchService
				} finally {
					try {
						watcher.close();
					} catch (IOException ignored) {
					}
				}
			}, "screenshot-watcher");
			watchThread.setDaemon(true);
			synchronized (lock) {
				currentWatchThread = watchThread;
			}
			watchThread.start();

		} catch (IOException e) {
			ScreenshotLogger.warn("Could not initialize watch service: {}", e.getMessage());
		}
	}

	/**
	 * Walks the tree under {@code root}, following symbolic links (including {@code root} itself).
	 * The visited paths keep the link path as prefix, so they can be relativized against {@code root}.
	 * Unreadable entries and link cycles are logged and skipped. So is the recycle bin, which the user may have put
	 * inside the screenshots directory.
	 */
	private static void walkFollowingLinks(@NonNull Path root, @NonNull Consumer<Path> onDirectory, @NonNull Consumer<Path> onFile) throws IOException {
		Path recycleBin = Config.getAbsoluteRecycleBinDir();
		Files.walkFileTree(root, EnumSet.of(FileVisitOption.FOLLOW_LINKS), Integer.MAX_VALUE, new SimpleFileVisitor<>() {
			@Override
			public @NonNull FileVisitResult preVisitDirectory(@NonNull Path dir, @NonNull BasicFileAttributes attrs) {
				if (PathUtils.isSameDirectory(dir, recycleBin)) return FileVisitResult.SKIP_SUBTREE;
				onDirectory.accept(dir);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) {
				onFile.accept(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public @NonNull FileVisitResult visitFileFailed(@NonNull Path file, @NonNull IOException e) {
				ScreenshotLogger.warn("Could not visit {}: {}", file, e.toString());
				return FileVisitResult.CONTINUE;
			}

			@Override
			public @NonNull FileVisitResult postVisitDirectory(@NonNull Path dir, @Nullable IOException e) {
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
	private static boolean watchNewDirectory(@NonNull WatchService watcher, @NonNull Path directory) {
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

		boolean added = false;
		for (Path file : files) {
			if (isScreenshot(file)) added |= addScreenshot(file);
		}
		return added;
	}

	/**
	 * @return false if the screenshot was already in the list
	 */
	private static boolean addScreenshot(@NonNull Path path) {
		File file = path.toFile();
		// a file can be reported both by the directory walk and by its own creation event
		synchronized (lock) {
			if (screenshots.stream().anyMatch(screenshot -> screenshot.file().equals(file))) return false;
		}

		Screenshot screenshot = new Screenshot(file, readMetadataWithRetry(file));
		synchronized (lock) {
			screenshots.add(screenshot);
		}
		return true;
	}

	private static void registerDirectory(@NonNull WatchService watcher, @NonNull Path dir) throws IOException {
		WatchKey key = dir.register(watcher,
				StandardWatchEventKinds.ENTRY_CREATE,
				StandardWatchEventKinds.ENTRY_DELETE
		);
		synchronized (lock) {
		watchedDirs.put(key, dir);
		}
	}

	private static @NonNull Metadata readMetadataWithRetry(@NonNull File file) {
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

	private static boolean isScreenshot(@NonNull Path path) {
		File file = path.toFile();
		String name = path.getFileName().toString().toLowerCase();
		return file.exists() && file.isFile() && ACCEPTED_SCREENSHOT_FILE_EXTENSIONS.stream().anyMatch(name::endsWith);
	}
}
