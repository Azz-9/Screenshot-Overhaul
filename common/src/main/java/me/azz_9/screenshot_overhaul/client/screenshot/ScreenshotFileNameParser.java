package me.azz_9.screenshot_overhaul.client.screenshot;

import static me.azz_9.screenshot_overhaul.CommonClass.MINECRAFT;
import static me.azz_9.screenshot_overhaul.utils.PathUtils.ILLEGAL_CHARS;
import static me.azz_9.screenshot_overhaul.utils.PathUtils.MAX_FILE_NAME_LENGTH;

import net.minecraft.SharedConstants;
import net.minecraft.util.Util;

import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;

import me.azz_9.flex_lib.platform.FlexMods;
import me.azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.azz_9.screenshot_overhaul.platform.Services;
import me.azz_9.screenshot_overhaul.utils.PathUtils;

public final class ScreenshotFileNameParser {

	// Tous les tokens supportés
	private static final Map<String, Supplier<String>> TOKENS;
	private static final String PNG_EXTENSION = ".png";

	public static final int MAX_FILE_STEM_LENGTH = MAX_FILE_NAME_LENGTH - PNG_EXTENSION.length();

	static {
		Map<String, Supplier<String>> map = new LinkedHashMap<>();
		map.put("datetime", Util::getFilenameFormattedDateTime);

		Supplier<LocalDateTime> now = LocalDateTime::now;
		map.put("year", () -> String.format(Locale.ROOT, "%04d", now.get().getYear()));
		map.put("month", () -> String.format(Locale.ROOT, "%02d", now.get().getMonthValue()));
		map.put("day", () -> String.format(Locale.ROOT, "%02d", now.get().getDayOfMonth()));
		map.put("hour", () -> String.format(Locale.ROOT, "%02d", now.get().getHour()));
		map.put("minute", () -> String.format(Locale.ROOT, "%02d", now.get().getMinute()));
		map.put("second", () -> String.format(Locale.ROOT, "%02d", now.get().getSecond()));

		map.put("worldname", () -> {
			if (MINECRAFT.getSingleplayerServer() != null)
				return MINECRAFT.getSingleplayerServer().getWorldData().getLevelName();
			else return "";
		});
		map.put("serverip", () -> {
			if (MINECRAFT.getCurrentServer() != null)
				return MINECRAFT.getCurrentServer().ip;
			else return "";
		});
		map.put("version", () -> SharedConstants.getCurrentVersion().id());
		map.put("shader", () -> {
			if (FlexMods.isIrisLoaded())
				return Services.PLATFORM.getShaderName();
			else return "";
		});
		map.put("advancement", () -> {
			String advancement = ScreenshotContext.ADVANCEMENT.get();
			return advancement != null ? advancement : "";
		});
		TOKENS = Collections.unmodifiableMap(map);
	}

	private ScreenshotFileNameParser() {
	}

	/**
	 * Résout le pattern de config et retourne un Path unique sous {@code screenshotsFolder}.
	 * Le pattern peut contenir des "/" pour des sous-dossiers, et des tokens <...>.
	 *
	 * @param screenshotsFolder dossier racine des screenshots (ex. .minecraft/screenshots)
	 * @param pattern           valeur de la ConfigOption (ex. "<year>/<month>/<datetime>")
	 * @return Path absolu vers le fichier .png, garanti inexistant
	 */
	public static Path resolve(Path screenshotsFolder, String pattern) {
		return resolve(screenshotsFolder, pattern, PNG_EXTENSION, MAX_FILE_STEM_LENGTH);
	}

	/**
	 * Résout le pattern de config et retourne un Path unique vers un dossier sous {@code screenshotsFolder}.
	 * Le pattern peut contenir des "/" pour des sous-dossiers, et des tokens <...>.
	 *
	 * @param screenshotsFolder dossier racine des screenshots (ex. .minecraft/screenshots)
	 * @param pattern           valeur de la ConfigOption (ex. "panorama_<datetime>")
	 * @return Path absolu vers le dossier, sans extension, garanti inexistant
	 */
	public static Path resolveDirectory(Path screenshotsFolder, String pattern) {
		return resolve(screenshotsFolder, pattern, "", MAX_FILE_NAME_LENGTH);
	}

	private static Path resolve(Path screenshotsFolder, String pattern, String extension, int maxNameLength) {
		String resolved = resolveTokens(pattern);

		// normalisation slash
		String normalized = resolved.replace('\\', '/');

		// suppression des segments vides
		String[] rawSegments = normalized.split("/", -1);

		List<String> segments = new ArrayList<>();
		for (int i = 0; i < rawSegments.length; i++) {
			String cleaned = i == rawSegments.length - 1
					? sanitizeName(rawSegments[i], maxNameLength)
					: sanitizeDirectoryName(rawSegments[i]);
			if (!cleaned.isEmpty()) {
				segments.add(cleaned);
			}
		}

		Path folder = screenshotsFolder;
		if (segments.isEmpty()) {
			return findNumericPath(folder, extension);
		} else {
			for (int i = 0; i < segments.size() - 1; i++) {
				folder = folder.resolve(segments.get(i));
			}
			return findUniquePath(folder, segments.getLast(), extension, maxNameLength);
		}
	}

	// -------------------------------------------------------------------------

	private static String resolveTokens(String pattern) {
		StringBuilder sb = new StringBuilder(pattern.length());

		int i = 0;
		while (i < pattern.length()) {
			int open = pattern.indexOf('<', i);

			if (open == -1) {
				sb.append(pattern, i, pattern.length());
				break;
			}

			sb.append(pattern, i, open);

			int close = pattern.indexOf('>', open + 1);

			if (close == -1) {
				sb.append(pattern, open, pattern.length());
				break;
			}

			String token = pattern.substring(open + 1, close);
			Supplier<String> supplier = TOKENS.get(token);

			if (supplier != null) {
				sb.append(supplier.get());
			} else {
				sb.append('<').append(token).append('>');
			}

			i = close + 1;
		}
		return sb.toString();
	}

	private static String sanitizeDirectoryName(String segment) {
		return sanitizeName(segment, MAX_FILE_NAME_LENGTH);
	}

	private static String sanitizeName(String name, int maxLength) {
		String s = sanitize(name);

		if (s.length() > maxLength) {
			s = s.substring(0, maxLength);
		}

		return s;
	}

	private static String sanitize(String segment) {
		String s = ILLEGAL_CHARS.matcher(segment.trim()).replaceAll("_");

		if (s.equals(".") || s.equals("..")) return "_";

		if (PathUtils.isReservedName(s)) {
			return "_" + s;
		}

		return s;
	}

	private static Path findUniquePath(Path folder, String name, String extension, int maxNameLength) {
		Path candidate = folder.resolve(name + extension);
		if (!Files.exists(candidate)) return candidate;

		int count = 2;
		while (true) {
			String strCount = String.valueOf(count);

			int maxLength = maxNameLength - (strCount.length() + 1);

			String truncatedName = name.length() > maxLength
					? name.substring(0, maxLength)
					: name;

			candidate = folder.resolve(truncatedName + "_" + strCount + extension);

			if (!Files.exists(candidate)) return candidate;
			count++;
		}
	}

	private static Path findNumericPath(Path folder, String extension) {
		int count = 1;

		while (true) {
			Path candidate = folder.resolve(count + extension);
			if (!Files.exists(candidate)) return candidate;
			count++;
		}
	}

	public static boolean validate(@Nullable String pattern) {
		if (pattern == null || pattern.isBlank()) {
			return false;
		}

		// check tokens
		int i = 0;
		while (i < pattern.length()) {
			int open = pattern.indexOf('<', i);
			if (open == -1) break;

			int close = pattern.indexOf('>', open + 1);
			if (close == -1) {
				return false;
			}
			if (close == open + 1) {
				return false;
			}

			String token = pattern.substring(open + 1, close);
			if (!TOKENS.containsKey(token)) {
				return false;
			}

			i = close + 1;
		}

		// orphan >
		if (stripTokens(pattern).contains(">")) {
			return false;
		}

		// illegal chars uniquement sur pattern brut hors tokens
		String staticPart = stripTokens(pattern);
		if (ILLEGAL_CHARS.matcher(staticPart).find()) {
			return false;
		}

		String[] segments = pattern.split("/", -1);

		for (String segment : segments) {
			if (segment.equals(".") || segment.equals("..") || PathUtils.isReservedName(segment) || segment.isEmpty()) {
				return false;
			}
		}

		// profondeur
		return pattern.split("/").length <= 8;
	}

	/**
	 * Retire les <token> du string pour analyser la partie statique uniquement.
	 */
	private static String stripTokens(String s) {
		return s.replaceAll("<[^>]*>", "");
	}
}
