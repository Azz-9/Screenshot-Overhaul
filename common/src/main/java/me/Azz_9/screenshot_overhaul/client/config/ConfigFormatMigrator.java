package me.Azz_9.screenshot_overhaul.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class ConfigFormatMigrator {

	private ConfigFormatMigrator() {
	}

	public static @NotNull JsonObject fromCamelCaseToSnakeCase(final @NotNull JsonObject root) {
		JsonObject newRoot = new JsonObject();

		for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
			String newKey = stringFromCamelCaseToSnakeCase(entry.getKey());
			JsonElement value = entry.getValue();
			if (value.isJsonObject()) {
				newRoot.add(newKey, fromCamelCaseToSnakeCase(value.getAsJsonObject()));
			} else {
				newRoot.add(newKey, value);
			}
		}

		return newRoot;
	}

	private static @NotNull String stringFromCamelCaseToSnakeCase(final @NotNull String input) {
		if (input.isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			if (Character.isUpperCase(c)) {
				if (i > 0 && !Character.isUpperCase(input.charAt(i - 1))) sb.append('_');
				sb.append(Character.toLowerCase(c));
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}
}
