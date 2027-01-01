package me.azz_9.screenshot_overhaul.utils;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import me.azz_9.screenshot_overhaul.testing.FakeMinecraft;

class PathUtilsTest {

	private static final Path GAME = FakeMinecraft.GAME_DIRECTORY;

	@TempDir
	Path temp;

	@BeforeEach
	void installGame() {
		FakeMinecraft.install();
	}

	// ---------------------------------------------------------------- stored paths

	@Test
	void aPathIsStoredRelativeToTheGameDirectory() {
		assertEquals(Path.of("screenshots"), PathUtils.toStoredPath(GAME.resolve("screenshots")));
		assertEquals(Path.of("..", "other"), PathUtils.toStoredPath(GAME.resolveSibling("other")));
		assertEquals(Path.of("b"), PathUtils.toStoredPath(GAME.resolve("a").resolve("..").resolve("b")));
	}

	@Test
	void aStoredPathLeadsBackToTheSameDirectory() {
		for (Path path : new Path[]{GAME, GAME.resolve("screenshots"), GAME.resolveSibling("other").resolve("dir")}) {
			assertEquals(path, PathUtils.toAbsolutePath(PathUtils.toStoredPath(path)));
		}
	}

	@Test
	@EnabledOnOs(OS.WINDOWS)
	void aPathOnAnotherDriveStaysAbsolute() {
		Path otherDrive = Path.of(GAME.getRoot().toString().startsWith("Q") ? "R:\\shots" : "Q:\\shots");

		assertEquals(otherDrive, PathUtils.toStoredPath(otherDrive));
		assertEquals(otherDrive, PathUtils.toAbsolutePath(otherDrive));
	}

	// ---------------------------------------------------------------- directories

	@Test
	void theSameDirectoryCanBeWrittenInTwoWays() throws IOException {
		Path directory = Files.createDirectory(temp.resolve("a"));

		assertTrue(PathUtils.isSameDirectory(directory, temp.resolve("a").resolve("..").resolve("a")));
		assertFalse(PathUtils.isSameDirectory(directory, temp));
		assertFalse(PathUtils.isSameDirectory(directory, temp.resolve("missing")));
		assertTrue(PathUtils.isSameDirectory(temp.resolve("missing"), temp.resolve("missing")));
	}

	@Test
	void theDefaultRecycleBinIsNextToTheScreenshots() throws IOException {
		Path screenshots = Files.createDirectory(temp.resolve("shots"));
		assertEquals(screenshots.toRealPath().resolveSibling("shots_recycle_bin"), PathUtils.defaultRecycleBinDir(screenshots));

		// not created yet
		assertEquals(temp.resolve("later_recycle_bin"), PathUtils.defaultRecycleBinDir(temp.resolve("later")));
	}

	@Test
	void theDefaultRecycleBinOfALinkIsNextToItsTarget() throws IOException {
		Path target = Files.createDirectories(temp.resolve("shared").resolve("shots"));
		Path link = temp.resolve("link");
		try {
			Files.createSymbolicLink(link, target);
		} catch (IOException | UnsupportedOperationException e) {
			assumeTrue(false, "Windows only lets administrators and developers create links");
		}

		assertEquals(target.toRealPath().resolveSibling("shots_recycle_bin"), PathUtils.defaultRecycleBinDir(link));
		assertTrue(PathUtils.isSameDirectory(link, target));
	}

	@Test
	void theDefaultRecycleBinOfARootIsInsideIt() {
		Path root = temp.toAbsolutePath().getRoot();
		assertEquals(root.resolve("recycle_bin"), PathUtils.defaultRecycleBinDir(root));
	}

	// ---------------------------------------------------------------- names

	@ParameterizedTest
	@ValueSource(strings = {"CON", "con", "Nul", "PRN", "aux", "COM1", "lpt9"})
	void theNamesOfWindowsAreReserved(final String name) {
		assertTrue(PathUtils.isReservedName(name));
		assertFalse(PathUtils.isValidFileName(name));
	}

	@ParameterizedTest
	@ValueSource(strings = {"shot.png", "2026-12-28_14.03.22.png", "été ☀.png", "console", "COM10", "...", ".hidden"})
	void anOrdinaryNameIsValid(final String name) {
		assertTrue(PathUtils.isValidFileName(name));
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "   ", ".", "..", " .. ", "a:b", "a\\b", "a*", "a?", "\"a\"", "<a>", "a|b", "a\nb"})
	void aNameThatNoSystemAcceptsIsInvalid(final String name) {
		assertFalse(PathUtils.isValidFileName(name));
	}

	@Test
	void aFileExistsOrNot() throws IOException {
		Files.createFile(temp.resolve("a.png"));

		assertTrue(PathUtils.exists(temp, "a.png"));
		assertFalse(PathUtils.exists(temp, "b.png"));
	}
}
