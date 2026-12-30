package me.Azz_9.screenshot_overhaul.client.metadata;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** A list written as a single text, with commas between its elements. A comma inside an element is written {@code \,}. */
public final class EscapedList {

	private static final char SEPARATOR = ',';
	private static final char ESCAPE = '\\';

	private EscapedList() {
	}

	/** @param separator a comma, with spaces around it if the text is for the user */
	public static String join(final List<String> elements, final String separator) {
		return elements.stream()
				.map(element -> element.replace("\\", "\\\\").replace(",", "\\,"))
				.collect(Collectors.joining(separator));
	}

	/** The elements of {@code text}, with the spaces around them but without the empty ones at the end. */
	public static List<String> split(final String text) {
		List<String> elements = new ArrayList<>();
		StringBuilder element = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == ESCAPE && i + 1 < text.length() && (text.charAt(i + 1) == SEPARATOR || text.charAt(i + 1) == ESCAPE)) {
				element.append(text.charAt(++i));
			} else if (c == SEPARATOR) {
				elements.add(element.toString());
				element.setLength(0);
			} else {
				element.append(c);
			}
		}
		elements.add(element.toString());

		while (!elements.isEmpty() && elements.getLast().isEmpty()) elements.removeLast();
		return elements;
	}
}
