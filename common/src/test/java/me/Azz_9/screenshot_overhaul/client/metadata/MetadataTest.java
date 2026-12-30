package me.Azz_9.screenshot_overhaul.client.metadata;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

class MetadataTest {

	@Test
	void aCopyIsEqualUntilOneOfThemChanges() {
		Metadata original = MetadataUtilsTest.full();
		Metadata copy = Metadata.copyOf(original);
		assertEquals(original, copy);
		assertEquals(original.hashCode(), copy.hashCode());

		copy.setX(0);
		assertNotEquals(original, copy);
		assertEquals(MetadataUtilsTest.full(), original);
	}

	/** The gallery compares the metadata to know what to save: a field left out would never be. */
	@Test
	void everyFieldCounts() {
		List<Consumer<Metadata>> changes = List.of(
				m -> m.setX(null), m -> m.setY(null), m -> m.setZ(null), m -> m.setDimension(null), m -> m.setBiome(null),
				m -> m.setSeed(null), m -> m.setWorldName(null), m -> m.setServerIp(null), m -> m.setWorldId(null),
				m -> m.setVersion(null), m -> m.setResourcePacks(List.of()), m -> m.setShader(null),
				m -> m.setTimestamp(null), m -> m.setPanoramaId(null), m -> m.setPanoramaFace(null));

		for (int i = 0; i < changes.size(); i++) {
			Metadata changed = MetadataUtilsTest.full();
			changes.get(i).accept(changed);
			assertNotEquals(MetadataUtilsTest.full(), changed, "change " + i);
		}
	}
}
