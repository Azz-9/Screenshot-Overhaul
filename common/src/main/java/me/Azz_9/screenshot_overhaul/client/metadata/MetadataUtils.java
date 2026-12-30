package me.Azz_9.screenshot_overhaul.client.metadata;

import static me.Azz_9.screenshot_overhaul.CommonClass.MINECRAFT;

import net.minecraft.SharedConstants;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackResources;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.LevelResource;

import org.jspecify.annotations.Nullable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.CRC32;

import me.Azz_9.screenshot_overhaul.ScreenshotLogger;
import me.Azz_9.screenshot_overhaul.client.config.Config;
import me.Azz_9.screenshot_overhaul.platform.Services;
import me.azz_9.flex_lib.platform.FlexMods;

public class MetadataUtils {

	private static final String KEY_X = "X";
	private static final String KEY_Y = "Y";
	private static final String KEY_Z = "Z";
	private static final String KEY_DIMENSION = "Dimension";
	private static final String KEY_BIOME = "Biome";
	private static final String KEY_SEED = "Seed";
	private static final String KEY_WORLD = "World";
	private static final String KEY_SERVER = "Server";
	private static final String KEY_WORLD_ID = "World ID";
	private static final String KEY_VERSION = "Version";
	private static final String KEY_RESOURCE_PACKS = "ResourcePacks";
	private static final String KEY_SHADER = "Shader";
	private static final String KEY_TIMESTAMP = "Timestamp";
	private static final String KEY_PANORAMA_ID = "PanoramaId";
	private static final String KEY_PANORAMA_FACE = "PanoramaFace";

	private static final Set<String> KEYS = Set.of(
			KEY_X, KEY_Y, KEY_Z, KEY_DIMENSION, KEY_BIOME, KEY_SEED, KEY_WORLD, KEY_SERVER, KEY_WORLD_ID, KEY_VERSION,
			KEY_RESOURCE_PACKS, KEY_SHADER, KEY_TIMESTAMP, KEY_PANORAMA_ID, KEY_PANORAMA_FACE
	);

	private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	/** Texte en Latin-1 : "clé \0 texte" */
	private static final String LATIN_TEXT = "tEXt";
	/** Texte en UTF-8 : "clé \0 compressé (1 byte) méthode (1 byte) langue \0 clé traduite \0 texte" */
	private static final String UNICODE_TEXT = "iTXt";

	private record Chunk(String type, byte[] data, byte[] crc) {
	}

	private record Text(String key, String value) {
	}

	public static void add(File imageFile, @Nullable Metadata meta) {
		try {
			byte[] originalBytes = Files.readAllBytes(imageFile.toPath());
			byte[] newBytes = injectIntoBytes(originalBytes, meta);
			Files.write(imageFile.toPath(), newBytes);
		} catch (Exception e) {
			ScreenshotLogger.error("Could not save screenshot metadata to {} : {}",
					Config.getAbsoluteScreenshotsDir().relativize(imageFile.toPath()), e.getMessage());
		}
	}

	/**
	 * Construit un chunk PNG de texte valide, tEXt ou iTXt si le texte a des caractères hors Latin-1 :
	 * [4 bytes longueur] [4 bytes type] [données] [4 bytes CRC]
	 */
	private static byte[] buildTextChunk(String keyword, String value) throws Exception {
		boolean latin = StandardCharsets.ISO_8859_1.newEncoder().canEncode(value);
		byte[] type = (latin ? LATIN_TEXT : UNICODE_TEXT).getBytes(StandardCharsets.US_ASCII);
		byte[] data = latin
				? (keyword + "\0" + value).getBytes(StandardCharsets.ISO_8859_1)
				// non compressé, sans langue ni clé traduite
				: (keyword + "\0\0\0\0\0" + value).getBytes(StandardCharsets.UTF_8);

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		DataOutputStream dos = new DataOutputStream(out);

		dos.writeInt(data.length);           // Longueur
		dos.write(type);                     // Type
		dos.write(data);                     // Contenu

		// CRC sur type + contenu
		CRC32 crc = new CRC32();
		crc.update(type);
		crc.update(data);
		dos.writeInt((int) crc.getValue());

		return out.toByteArray();
	}

	private static void readSignature(DataInputStream in) throws IOException {
		if (!Arrays.equals(in.readNBytes(PNG_SIGNATURE.length), PNG_SIGNATURE)) throw new IOException("Not a PNG file");
	}

	private static Chunk readChunk(DataInputStream in) throws IOException {
		int length = in.readInt();
		byte[] type = new byte[4];
		in.readFully(type);
		// vérifié avant d'allouer : la longueur d'un fichier corrompu peut dépasser la mémoire
		if (length < 0 || length > in.available()) throw new EOFException("Truncated or corrupted PNG file");

		byte[] data = new byte[length];
		in.readFully(data);
		byte[] crc = new byte[4];
		in.readFully(crc);
		return new Chunk(new String(type, StandardCharsets.US_ASCII), data, crc);
	}

	/** Le texte d'un chunk, ou null si ce n'en est pas un, ou un iTXt que le mod n'a pas pu écrire. */
	private static @Nullable Text parseText(Chunk chunk) {
		boolean unicode = chunk.type().equals(UNICODE_TEXT);
		if (!unicode && !chunk.type().equals(LATIN_TEXT)) return null;

		String raw = new String(chunk.data(), unicode ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1);
		int keyEnd = raw.indexOf('\0');
		if (keyEnd == -1) return null;
		String key = raw.substring(0, keyEnd);
		if (!unicode) return new Text(key, raw.substring(keyEnd + 1));

		String header = "\0\0\0\0\0";
		return raw.startsWith(header, keyEnd) ? new Text(key, raw.substring(keyEnd + header.length())) : null;
	}

	/**
	 * Injecte les chunks après le IHDR (position 33 dans tout PNG valide)
	 */
	private static byte[] injectChunks(byte[] original, List<byte[]> chunks) throws Exception {
		// Les 8 premiers bytes = signature PNG
		// Bytes 8-32 = chunk IHDR (longueur fixe)
		int insertAt = 33;

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.write(original, 0, insertAt);     // Signature + IHDR

		for (byte[] chunk : chunks) {
			out.write(chunk);                 // Nos chunks custom
		}

		out.write(original, insertAt, original.length - insertAt); // Reste du fichier
		return out.toByteArray();
	}

	public static byte[] injectIntoBytes(byte[] originalBytes, @Nullable Metadata meta) throws Exception {
		if (meta == null) return originalBytes;

		List<byte[]> textChunks = new ArrayList<>();
		if (meta.getX() != null) textChunks.add(buildTextChunk(KEY_X, String.valueOf(meta.getX())));
		if (meta.getY() != null) textChunks.add(buildTextChunk(KEY_Y, String.valueOf(meta.getY())));
		if (meta.getZ() != null) textChunks.add(buildTextChunk(KEY_Z, String.valueOf(meta.getZ())));
		if (meta.getDimension() != null)
			textChunks.add(buildTextChunk(KEY_DIMENSION, meta.getDimension().toString()));
		if (meta.getBiome() != null) textChunks.add(buildTextChunk(KEY_BIOME, meta.getBiome().toString()));
		if (meta.getSeed() != null) textChunks.add(buildTextChunk(KEY_SEED, String.valueOf(meta.getSeed())));
		if (meta.getWorldName() != null) textChunks.add(buildTextChunk(KEY_WORLD, meta.getWorldName()));
		if (meta.getServerIp() != null) textChunks.add(buildTextChunk(KEY_SERVER, meta.getServerIp()));
		if (meta.getWorldId() != null) textChunks.add(buildTextChunk(KEY_WORLD_ID, meta.getWorldId()));
		if (meta.getVersion() != null) textChunks.add(buildTextChunk(KEY_VERSION, meta.getVersion()));
		if (!meta.getResourcePacks().isEmpty())
			textChunks.add(buildTextChunk(KEY_RESOURCE_PACKS, EscapedList.join(meta.getResourcePacks(), ",")));
		if (meta.getShader() != null) textChunks.add(buildTextChunk(KEY_SHADER, meta.getShader()));
		if (meta.getTimestamp() != null)
			textChunks.add(buildTextChunk(KEY_TIMESTAMP, String.valueOf(meta.getTimestamp())));
		if (meta.getPanoramaId() != null) textChunks.add(buildTextChunk(KEY_PANORAMA_ID, meta.getPanoramaId()));
		if (meta.getPanoramaFace() != null)
			textChunks.add(buildTextChunk(KEY_PANORAMA_FACE, String.valueOf(meta.getPanoramaFace())));

		return injectChunks(originalBytes, textChunks);
	}

	public static Metadata read(File imageFile) throws Exception {
		Map<String, String> meta = new LinkedHashMap<>();
		try (DataInputStream in = new DataInputStream(new FileInputStream(imageFile))) {
			readSignature(in);
			while (in.available() > 0) {
				Chunk chunk = readChunk(in);
				Text text = parseText(chunk);
				if (text != null) meta.put(text.key(), text.value());
				if (chunk.type().equals("IEND")) break;
			}
		}

		return new Metadata(
				meta.containsKey(KEY_X) ? Integer.parseInt(meta.get(KEY_X)) : null,
				meta.containsKey(KEY_Y) ? Integer.parseInt(meta.get(KEY_Y)) : null,
				meta.containsKey(KEY_Z) ? Integer.parseInt(meta.get(KEY_Z)) : null,
				meta.containsKey(KEY_DIMENSION) ? Identifier.tryParse(meta.get(KEY_DIMENSION)) : null,
				meta.containsKey(KEY_BIOME) ? Identifier.tryParse(meta.get(KEY_BIOME)) : null,
				meta.containsKey(KEY_SEED) ? Long.parseLong(meta.get(KEY_SEED)) : null,
				meta.get(KEY_WORLD),
				meta.get(KEY_SERVER),
				meta.get(KEY_WORLD_ID),
				meta.get(KEY_VERSION),
				meta.containsKey(KEY_RESOURCE_PACKS) ? EscapedList.split(meta.get(KEY_RESOURCE_PACKS)) : List.of(),
				meta.get(KEY_SHADER),
				meta.containsKey(KEY_TIMESTAMP) ? Long.parseLong(meta.get(KEY_TIMESTAMP)) : null,
				meta.get(KEY_PANORAMA_ID),
				meta.containsKey(KEY_PANORAMA_FACE) ? Integer.parseInt(meta.get(KEY_PANORAMA_FACE)) : null
		);
	}

	public static Metadata collect(@Nullable String panoramaId, @Nullable Integer faceIndex) {
		if (MINECRAFT.player == null || MINECRAFT.level == null)
			return new Metadata(
					null, null, null,
					null, null, null, null, null, null,
					SharedConstants.getCurrentVersion().name(),
					MINECRAFT.getResourceManager().listPacks().map(PackResources::packId).toList(),
					null, System.currentTimeMillis(), panoramaId, faceIndex
			);

		IntegratedServer singleplayerServer = MINECRAFT.getSingleplayerServer();

		String serverIp = null;
		String worldName = null;

		if (MINECRAFT.getCurrentServer() != null) {
			serverIp = MINECRAFT.getCurrentServer().ip;
		} else if (singleplayerServer != null) {
			worldName = singleplayerServer.getWorldData().getLevelName();
		}

		ResourceKey<Biome> biomeKey = MINECRAFT.level.getBiome(MINECRAFT.player.getOnPos()).unwrapKey().orElse(null);
		Identifier biomeId = biomeKey == null ? null : biomeKey.identifier();

		Long seed = null;
		if (singleplayerServer != null && singleplayerServer.getAllLevels().iterator().hasNext()) {
			seed = singleplayerServer.getAllLevels().iterator().next().getSeed();
		}

		String shader = null;
		if (FlexMods.isIrisLoaded()) {
			shader = Services.PLATFORM.getShaderName();
		}

		return new Metadata(
				(int) Math.floor(MINECRAFT.player.getX()),
				(int) Math.floor(MINECRAFT.player.getY()),
				(int) Math.floor(MINECRAFT.player.getZ()),
				MINECRAFT.level.dimension().identifier(),
				biomeId,
				seed,
				worldName,
				serverIp,
				getWorldId(),
				SharedConstants.getCurrentVersion().id(),
				MINECRAFT.getResourcePackRepository().getSelectedPacks()
						.stream()
						.filter(pack -> !pack.isRequired() || pack.getId().equals("vanilla"))
						.map(pack -> pack.getTitle().getString())
						.toList()
						.reversed(),
				shader,
				System.currentTimeMillis(),
				panoramaId,
				faceIndex
		);
	}

	public static Metadata collect() {
		return collect(null, null);
	}

	public static void update(File imageFile, @Nullable Metadata meta) {
		try {
			byte[] originalBytes = Files.readAllBytes(imageFile.toPath());
			byte[] stripped = stripTextChunks(originalBytes);
			byte[] newBytes = injectIntoBytes(stripped, meta);
			Files.write(imageFile.toPath(), newBytes);
		} catch (Exception e) {
			ScreenshotLogger.error("Could not update screenshot metadata for {} : {}",
					Config.getAbsoluteScreenshotsDir().relativize(imageFile.toPath()), e.getMessage());
		}
	}

	/**
	 * Retourne les bytes PNG sans aucun chunk tEXt, ni les iTXt du mod : les autres logiciels y mettent autre chose (XMP)
	 */
	private static byte[] stripTextChunks(byte[] original) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		DataOutputStream dos = new DataOutputStream(out);
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(original));

		readSignature(in);
		dos.write(PNG_SIGNATURE);

		while (in.available() > 0) {
			Chunk chunk = readChunk(in);
			if (chunk.type().equals(LATIN_TEXT)) continue; // On saute les chunks existants
			Text text = parseText(chunk);
			if (text != null && KEYS.contains(text.key())) continue;

			// On réécrit les autres chunks intacts
			dos.writeInt(chunk.data().length);
			dos.writeBytes(chunk.type());
			dos.write(chunk.data());
			dos.write(chunk.crc());
		}

		return out.toByteArray();
	}

	public static @Nullable String getWorldId() {
		if (MINECRAFT.getSingleplayerServer() != null) {
			// the root is "<world>/."
			Path world = MINECRAFT.getSingleplayerServer().getWorldPath(LevelResource.ROOT).getParent();
			return world == null ? null : world.getFileName().toString();
		}

		return null;
	}
}
