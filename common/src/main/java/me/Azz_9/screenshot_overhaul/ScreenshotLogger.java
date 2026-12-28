package me.Azz_9.screenshot_overhaul;

import static me.Azz_9.screenshot_overhaul.Constants.MOD_ID;
import static me.Azz_9.screenshot_overhaul.Constants.MOD_NAME;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ScreenshotLogger {
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static void info(String message, @Nullable Object... args) {
		LOGGER.info("[" + MOD_NAME + "] " + message, args);
	}

	public static void warn(String message, @Nullable Object... args) {
		LOGGER.warn("[" + MOD_NAME + "] " + message, args);
	}

	public static void error(String message, @Nullable Object... args) {
		LOGGER.error("[" + MOD_NAME + "] " + message, args);
	}

	public static void debug(String message, @Nullable Object... args) {
		LOGGER.debug("[" + MOD_NAME + "] " + message, args);
	}
}
