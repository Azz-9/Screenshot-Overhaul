package me.Azz_9.screenshot_overhaul.utils;

import static org.apache.commons.lang3.StringUtils.capitalize;


public class StringUtils {

	public static String pretty(String s) {
		return capitalize(s.trim().replace('_', ' '));
	}
}
