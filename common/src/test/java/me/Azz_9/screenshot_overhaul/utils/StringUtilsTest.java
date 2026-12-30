package me.Azz_9.screenshot_overhaul.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StringUtilsTest {

	@Test
	void anIdentifierBecomesReadable() {
		assertEquals("Old growth birch forest", StringUtils.pretty("old_growth_birch_forest"));
		assertEquals("Plains", StringUtils.pretty(" plains "));
		assertEquals("", StringUtils.pretty(""));
	}
}
