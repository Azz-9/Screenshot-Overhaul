package me.azz_9.screenshot_overhaul.client.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class AbstractLruTextureCacheTest {

	private final List<String> closed = new ArrayList<>();

	private record Texture(String name, List<String> closed) implements AutoCloseable {
		@Override
		public void close() throws Exception {
			closed.add(name);
			throw new Exception("ignored by the cache");
		}
	}

	private final class Cache extends AbstractLruTextureCache<String, Texture> {
		private final Map<String, Texture> small = createCache(2);
		private final Map<String, Texture> big = createCache(1);

		private Texture get(final String key) {
			return get(small, key, name -> new Texture(name, closed));
		}
	}

	private final Cache cache = new Cache();

	@Test
	void aTextureIsLoadedOnce() {
		assertSame(cache.get("a"), cache.get("a"));
	}

	@Test
	void theLeastRecentlyUsedIsClosed() {
		cache.get("a");
		cache.get("b");
		cache.get("a");

		cache.get("c");
		assertEquals(List.of("b"), closed);

		cache.get("d");
		assertEquals(List.of("b", "a"), closed);
	}

	@Test
	void everythingIsClosedWhenCleared() {
		cache.get("a");
		cache.get(cache.big, "b", name -> new Texture(name, closed));

		cache.clear();

		assertEquals(List.of("a", "b"), closed);
		assertEquals(Map.of(), cache.small);
		assertEquals(Map.of(), cache.big);
	}
}
