package me.Azz_9.screenshot_overhaul.client.screenshot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;

/**
 * What the user said about the screenshots of a directory, kept in a file inside it. A screenshot is known by its path
 * relative to the directory.
 */
public final class ScreenshotStates {

	private static final String STATES_FILE_NAME = "screenshot-states.json";

	private final Path directory;
	private final Path statesFile;

	private HashMap<String, ScreenshotState> states = new HashMap<>();

	/** Without any state until {@link #load}. */
	public ScreenshotStates(final Path directory) {
		this.directory = directory;
		this.statesFile = directory.resolve(STATES_FILE_NAME);
	}

	public Path directory() {
		return directory;
	}

	public void load() {
		if (!Files.exists(statesFile)) return;

		ScreenshotLogger.info("Loading screenshot-states.json");
		try (Reader reader = Files.newBufferedReader(statesFile)) {
			Type type = new TypeToken<HashMap<String, ScreenshotState>>() {
			}.getType();
			HashMap<String, ScreenshotState> result = new Gson().fromJson(reader, type);
			states = result != null ? result : new HashMap<>();
		} catch (IOException | JsonParseException e) {
			ScreenshotLogger.error("Failed to load screenshot-states.json {}", e.getMessage());
		}
	}

	public void save() {
		ScreenshotLogger.info("Saving screenshot-states.json");
		clean();
		try {
			Files.createDirectories(statesFile.getParent());
			try (Writer writer = Files.newBufferedWriter(statesFile)) {
				new GsonBuilder().setPrettyPrinting().create().toJson(states, writer);
			}
		} catch (IOException e) {
			ScreenshotLogger.error("Failed to save screenshot-states.json {}", e.getMessage());
		}
	}

	public void setFavorite(String filePathRelativeToScreenshotDir, boolean favorite) {
		if (states.containsKey(filePathRelativeToScreenshotDir)) {
			states.get(filePathRelativeToScreenshotDir).favorite = favorite;
		} else {
			states.put(filePathRelativeToScreenshotDir, new ScreenshotState(favorite, false));
		}
	}

	public void setHiddenFromMap(String filePathRelativeToScreenshotDir, boolean hiddenFromMap) {
		if (states.containsKey(filePathRelativeToScreenshotDir)) {
			states.get(filePathRelativeToScreenshotDir).hiddenFromMap = hiddenFromMap;
		} else {
			states.put(filePathRelativeToScreenshotDir, new ScreenshotState(false, hiddenFromMap));
		}
	}

	public boolean isFavorite(String filePathRelativeToScreenshotDir) {
		if (!states.containsKey(filePathRelativeToScreenshotDir)) return false;
		return states.get(filePathRelativeToScreenshotDir).favorite;
	}

	public boolean isHiddenFromMap(String filePathRelativeToScreenshotDir) {
		if (!states.containsKey(filePathRelativeToScreenshotDir)) return false;
		return states.get(filePathRelativeToScreenshotDir).hiddenFromMap;
	}

	public void remove(String filePathRelativeToScreenshotDir) {
		states.remove(filePathRelativeToScreenshotDir);
	}

	/** Gives the states of a file, or of a directory and everything in it, to its new path. */
	public void changeFilePath(String oldFilePathRelativeToScreenshotDir, String newFilePathRelativeToScreenshotDir) {
		String oldDirectory = oldFilePathRelativeToScreenshotDir + File.separator;
		for (String path : List.copyOf(states.keySet())) {
			if (path.equals(oldFilePathRelativeToScreenshotDir) || path.startsWith(oldDirectory)) {
				String end = path.substring(oldFilePathRelativeToScreenshotDir.length());
				states.put(newFilePathRelativeToScreenshotDir + end, states.remove(path));
			}
		}
	}

	public void changeFilePath(Path oldFilePathRelativeToScreenshotDir, Path newFilePathRelativeToScreenshotDir) {
		changeFilePath(oldFilePathRelativeToScreenshotDir.toString(), newFilePathRelativeToScreenshotDir.toString());
	}

	public void changeAbsoluteFilePath(Path oldAbsoluteFilePath, Path newAbsoluteFilePath) {
		changeFilePath(
				directory.relativize(oldAbsoluteFilePath),
				directory.relativize(newAbsoluteFilePath)
		);
	}

	public void clean() {
		states.entrySet().removeIf(entry -> {
			ScreenshotState state = entry.getValue();
			Path screenshot = directory.resolve(entry.getKey());

			return state.isDefault() || !Files.exists(screenshot);
		});
	}

	private static class ScreenshotState {
		private boolean favorite;
		private boolean hiddenFromMap;

		public ScreenshotState(boolean favorite, boolean hiddenFromMap) {
			this.favorite = favorite;
			this.hiddenFromMap = hiddenFromMap;
		}

		public boolean isDefault() {
			return !favorite && !hiddenFromMap;
		}

		@Override
		public String toString() {
			return "ScreenshotState{" +
					"favorite=" + favorite +
					", hiddenFromMap=" + hiddenFromMap +
					'}';
		}
	}
}
