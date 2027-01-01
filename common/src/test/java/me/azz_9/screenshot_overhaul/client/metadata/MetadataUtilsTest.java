package me.azz_9.screenshot_overhaul.client.metadata;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

import me.azz_9.screenshot_overhaul.testing.GameTestSupport;

class MetadataUtilsTest extends GameTestSupport {

	/** With a value in every field. */
	static Metadata full() {
		return new Metadata(-12, 64, 30_000_000, Identifier.withDefaultNamespace("overworld"), Identifier.fromNamespaceAndPath("mod", "red_forest"),
				Long.MIN_VALUE, "Été à la mer", "localhost:25565", "New World", "26.4.1", List.of("Vanilla", "Faithful 32x"),
				"Complementary", 1_798_000_000_000L, "3f0c1d1e-0000-0000-0000-000000000000", 5);
	}

	private File file(final byte[] content) throws IOException {
		return Files.write(screenshotsDir.resolve("a.png"), content).toFile();
	}

	/** The types of the chunks of a PNG, in order; fails on a wrong checksum. */
	private static List<String> chunks(final byte[] png) throws IOException {
		List<String> types = new ArrayList<>();
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(png));
		in.skipNBytes(8);
		while (in.available() > 0) {
			byte[] typeAndData = new byte[in.readInt() + 4];
			in.readFully(typeAndData);
			CRC32 crc = new CRC32();
			crc.update(typeAndData);
			assertEquals((int) crc.getValue(), in.readInt(), "checksum");
			types.add(new String(typeAndData, 0, 4, StandardCharsets.US_ASCII));
		}
		return types;
	}

	private static long textChunks(final Path file) throws IOException {
		return chunks(Files.readAllBytes(file)).stream().filter("tEXt"::equals).count();
	}

	@Test
	void everyFieldIsReadAsItWasWritten() throws Exception {
		assertEquals(full(), MetadataUtils.read(file(MetadataUtils.injectIntoBytes(png(), full()))));
	}

	@Test
	void whatIsNotKnownIsNotWritten() throws Exception {
		assertArrayEquals(png(), MetadataUtils.injectIntoBytes(png(), Metadata.empty()));
		assertArrayEquals(png(), MetadataUtils.injectIntoBytes(png(), null));
		assertEquals(Metadata.empty(), MetadataUtils.read(file(png())));
	}

	@Test
	void theImageIsStillOne() throws Exception {
		byte[] withMetadata = MetadataUtils.injectIntoBytes(png(), full());

		List<String> chunks = chunks(withMetadata);
		assertEquals("IHDR", chunks.getFirst());
		assertEquals("IEND", chunks.getLast());
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(withMetadata));
		assertEquals(4, image.getWidth());
		assertEquals(3, image.getHeight());
	}

	@Test
	void theMetadataIsAddedToAFile() throws Exception {
		File file = file(png());
		MetadataUtils.add(file, full());
		assertEquals(full(), MetadataUtils.read(file));
	}

	@Test
	void anUpdateReplacesTheMetadata() throws Exception {
		File file = file(MetadataUtils.injectIntoBytes(png(), full()));
		Metadata edited = Metadata.empty();
		edited.setX(1);
		edited.setWorldName("Other");

		MetadataUtils.update(file, edited);
		assertEquals(edited, MetadataUtils.read(file));
		assertEquals(2, textChunks(file.toPath()));

		MetadataUtils.update(file, Metadata.empty());
		assertArrayEquals(png(), Files.readAllBytes(file.toPath()), "nothing but the metadata changed");
	}

	@Test
	void anIdentifierThatIsNotOneIsForgotten() throws Exception {
		byte[] bytes = MetadataUtils.injectIntoBytes(png(), full());
		String text = new String(bytes, StandardCharsets.ISO_8859_1).replace("minecraft:overworld", "minecraft:OVERWORLD");

		Metadata read = MetadataUtils.read(file(text.getBytes(StandardCharsets.ISO_8859_1)));
		assertNull(read.getDimension());
		assertEquals(full().getBiome(), read.getBiome());
	}

	@Test
	void aFileThatIsNotAnImageCannotBeRead() {
		assertThrows(Exception.class, () -> MetadataUtils.read(file("this is not an image".getBytes(StandardCharsets.UTF_8))));
	}

	@Test
	void aFileThatIsCutCannotBeReadButCanBeDeleted() throws IOException {
		File cut = file(Arrays.copyOf(png(), 40));
		assertThrows(Exception.class, () -> MetadataUtils.read(cut));
		Files.delete(cut.toPath());
	}

	@Test
	void aFileThatIsMissingIsNotCreated() {
		File missing = screenshotsDir.resolve("missing.png").toFile();
		MetadataUtils.add(missing, full());
		MetadataUtils.update(missing, full());
		assertFalse(missing.exists());
	}

	@Test
	void aNameInAnyAlphabetIsKept() throws Exception {
		Metadata metadata = Metadata.empty();
		metadata.setWorldName("Новый мир 世界");
		assertEquals("Новый мир 世界", MetadataUtils.read(file(MetadataUtils.injectIntoBytes(png(), metadata))).getWorldName());
	}

	@Test
	void anUpdateReplacesANameInAnyAlphabet() throws Exception {
		Metadata metadata = Metadata.empty();
		metadata.setWorldName("世界");
		File file = file(MetadataUtils.injectIntoBytes(png(), metadata));

		MetadataUtils.update(file, Metadata.empty());

		assertArrayEquals(png(), Files.readAllBytes(file.toPath()));
	}

	/** An image editor writes what it did in the same kind of chunk as our names. */
	@Test
	void theTextsOfTheOtherProgramsAreKept() throws Exception {
		Metadata metadata = Metadata.empty();
		metadata.setWorldName("世界");
		String ours = new String(MetadataUtils.injectIntoBytes(png(), metadata), StandardCharsets.ISO_8859_1);
		// the checksum is wrong, but nothing reads it before the image is opened
		byte[] theirs = ours.replace("World\0", "Other\0").getBytes(StandardCharsets.ISO_8859_1);
		File file = file(theirs);
		assertEquals(Metadata.empty(), MetadataUtils.read(file));

		MetadataUtils.update(file, Metadata.empty());

		assertArrayEquals(theirs, Files.readAllBytes(file.toPath()));
	}

	@Test
	void aFileThatIsNotAnImageIsNotChanged() throws Exception {
		byte[] text = "this is not an image, but it is longer than a header".getBytes(StandardCharsets.UTF_8);
		File file = file(text);
		MetadataUtils.update(file, full());
		assertArrayEquals(text, Files.readAllBytes(file.toPath()));
	}

	@Test
	void aResourcePackCanHaveACommaInItsName() throws Exception {
		Metadata metadata = Metadata.empty();
		metadata.setResourcePacks(List.of("Vanilla", "Bigger, Better"));
		assertEquals(metadata, MetadataUtils.read(file(MetadataUtils.injectIntoBytes(png(), metadata))));
	}
}
