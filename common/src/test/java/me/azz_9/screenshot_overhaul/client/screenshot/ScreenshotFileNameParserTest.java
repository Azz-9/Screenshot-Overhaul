package me.azz_9.screenshot_overhaul.client.screenshot;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.SharedConstants;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import me.azz_9.flex_lib.FlexConstants;
import me.azz_9.screenshot_overhaul.client.config.Config;
import me.azz_9.screenshot_overhaul.client.panorama.ScreenshotContext;
import me.azz_9.screenshot_overhaul.testing.FakeFlexPlatform;
import me.azz_9.screenshot_overhaul.testing.FakePlatformHelper;
import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

class ScreenshotFileNameParserTest extends GameTestSupport {

	/** Where the pattern leads, relative to the screenshots directory and with '/'. */
	private String resolve(final String pattern) {
		return relative(ScreenshotFileNameParser.resolve(screenshotsDir, pattern));
	}

	private String relative(final Path path) {
		assertTrue(path.normalize().startsWith(screenshotsDir), () -> path + " is out of the screenshots directory");
		return screenshotsDir.relativize(path).toString().replace('\\', '/');
	}

	// ---------------------------------------------------------------- tokens

	@Test
	void theDateIsReplaced() {
		assertTrue(resolve("<year>-<month>-<day>_<hour>.<minute>.<second>").matches("\\d{4}-\\d\\d-\\d\\d_\\d\\d\\.\\d\\d\\.\\d\\d\\.png"));
		assertTrue(resolve(Config.DEFAULT_SCREENSHOTS_FILE_NAME).matches("\\d{4}-\\d\\d-\\d\\d_\\d\\d\\.\\d\\d\\.\\d\\d\\.png"));
	}

	@Test
	void theDateHasTheSameDigitsInEveryLanguage() {
		Locale language = Locale.getDefault();
		try {
			Locale.setDefault(Locale.of("ar", "EG"));
			assertTrue(resolve("<year>").matches("[0-9]{4}\\.png"));
		} finally {
			Locale.setDefault(language);
		}
	}

	@Test
	void theVersionIsReplaced() {
		assertEquals(SharedConstants.getCurrentVersion().id() + ".png", resolve("<version>"));
	}

	@Test
	void theServerIsReplacedOnAServerOnly() {
		assertEquals("on.png", resolve("on<serverip><worldname>"));

		game.setCurrentServer("localhost:25565");
		assertEquals("onlocalhost_25565.png", resolve("on<serverip><worldname>"));
	}

	@Test
	void theShaderIsReplacedWithIrisOnly() {
		assertEquals("a.png", resolve("a<shader>"));

		FakeFlexPlatform.LOADED_MODS.add(FlexConstants.IRIS_ID);
		assertEquals("a" + FakePlatformHelper.SHADER + ".png", resolve("a<shader>"));
	}

	@Test
	void theAdvancementIsReplacedWhileItsScreenshotIsTaken() {
		ScreenshotContext.runWithAdvancement("mine_diamond", () -> assertEquals("mine_diamond.png", resolve("<advancement>")));
		assertEquals("a.png", resolve("a<advancement>"));
	}

	@Test
	void whatIsNotATokenIsKept() {
		assertEquals("_foo_.png", resolve("<foo>"));
		assertEquals("a_year.png", resolve("a<year"));
	}

	// ---------------------------------------------------------------- folders and names

	@Test
	void theSlashesMakeFolders() {
		assertEquals("a/b/c.png", resolve("a/b\\c"));
		assertEquals("a/b.png", resolve("/a// b /"));
	}

	@Test
	void theResultStaysInTheScreenshotsDirectory() {
		assertEquals("_/_/_.png", resolve("../../.."));
	}

	@Test
	void theNamesThatWindowsRefusesAreChanged() {
		assertEquals("_con/_NUL.png", resolve("con/NUL"));
		assertEquals("a_b_c.png", resolve("a:b|c"));
	}

	@Test
	void anEmptyNameIsReplacedByANumber() throws IOException {
		assertEquals("1.png", resolve("<worldname>"));

		Files.createFile(screenshotsDir.resolve("1.png"));
		assertEquals("2.png", resolve(""));
	}

	@Test
	void aNameThatIsTakenGetsANumber() throws IOException {
		Files.createFile(screenshotsDir.resolve("a.png"));
		assertEquals("a_2.png", resolve("a"));

		Files.createFile(screenshotsDir.resolve("a_2.png"));
		assertEquals("a_3.png", resolve("a"));
	}

	@Test
	void aNameThatIsTooLongIsCut() throws IOException {
		String tooLong = "a".repeat(300);
		String cut = resolve(tooLong);
		assertEquals("a".repeat(251) + ".png", cut);

		Files.createFile(screenshotsDir.resolve(cut));
		assertEquals("a".repeat(249) + "_2.png", resolve(tooLong));
	}

	@Test
	void aDirectoryHasNoExtension() throws IOException {
		assertEquals("a/panorama", relative(ScreenshotFileNameParser.resolveDirectory(screenshotsDir, "a/panorama")));

		Files.createDirectories(screenshotsDir.resolve("a").resolve("panorama"));
		assertEquals("a/panorama_2", relative(ScreenshotFileNameParser.resolveDirectory(screenshotsDir, "a/panorama")));
		assertEquals("a".repeat(255), relative(ScreenshotFileNameParser.resolveDirectory(screenshotsDir, "a".repeat(300))));
	}

	// ---------------------------------------------------------------- validation

	@ParameterizedTest
	@ValueSource(strings = {
			Config.DEFAULT_SCREENSHOTS_FILE_NAME, Config.DEFAULT_PANORAMA_FOLDER_NAME, "shot", "<year>/<month>/<day>",
			"<worldname><serverip>/<version> <shader>", "<hour>.<minute>.<second>", "<advancement>", "1/2/3/4/5/6/7/8"
	})
	void aPatternIsValid(final String pattern) {
		assertTrue(ScreenshotFileNameParser.validate(pattern));
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
			"", "  ", "<", "<>", "<year", "<foo>", "<Year>", "a>b", "<year>>", "a:b", "a\\b", "a?", "/a", "a/", "a//b",
			".", "..", "../a", "a/./b", "CON", "a/nul", "1/2/3/4/5/6/7/8/9"
	})
	void aPatternIsInvalid(final String pattern) {
		assertFalse(ScreenshotFileNameParser.validate(pattern));
	}
}
