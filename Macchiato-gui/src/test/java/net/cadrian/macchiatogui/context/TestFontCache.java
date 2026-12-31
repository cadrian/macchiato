/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.context;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

public class TestFontCache {

	private static final String BRAVURA = "/fonts/bravura/redist/otf/Bravura.otf";

	@Test
	public void cacheHitAndVersionInvalidation() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-font-cache");
		try {
			final AtomicInteger calls = new AtomicInteger();
			final FontConverter converter = new FontConverter() {
				@Override
				public String version() {
					return "test-1";
				}

				@Override
				public void convert(final Path source, final Path target) throws IOException {
					calls.incrementAndGet();
					writeFakeTtf(target);
				}
			};
			final FontCache cache = new FontCache(dir, converter);
			final Path first = cache.getCachedFont(BRAVURA);
			final Path second = cache.getCachedFont(BRAVURA);
			assertEquals(first, second);
			assertEquals(1, calls.get());
			assertTrue(Files.size(first) > 12);

			final FontCache version2 = new FontCache(dir, new FontConverter() {
				@Override
				public String version() {
					return "test-2";
				}

				@Override
				public void convert(final Path source, final Path target) throws IOException {
					calls.incrementAndGet();
					writeFakeTtf(target);
				}
			});
			final Path changed = version2.getCachedFont(BRAVURA);
			assertTrue(!first.equals(changed));
			assertEquals(2, calls.get());
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void corruptCacheIsRecreatedAndUnavailableConverterReturnsNull() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-font-cache");
		try {
			final AtomicInteger calls = new AtomicInteger();
			final FontConverter converter = new FontConverter() {
				@Override
				public String version() {
					return "test";
				}

				@Override
				public void convert(final Path source, final Path target) throws IOException {
					calls.incrementAndGet();
					writeFakeTtf(target);
				}
			};
			final FontCache cache = new FontCache(dir, converter);
			final Path first = cache.getCachedFont(BRAVURA);
			Files.write(first, new byte[] { 1, 2, 3 });
			final Path repaired = cache.getCachedFont(BRAVURA);
			assertEquals(first, repaired);
			assertEquals(2, calls.get());

			final FontCache failing = new FontCache(dir, new FontConverter() {
				@Override
				public String version() {
					return "test";
				}

				@Override
				public void convert(final Path source, final Path target) throws IOException {
					throw new IOException("python unavailable");
				}
			});
			assertNull(failing.tryGetCachedFont("/fonts/missing.otf"));
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void concurrentCacheAccessConvertsOnce() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-font-cache");
		final var pool = Executors.newFixedThreadPool(4);
		try {
			final AtomicInteger calls = new AtomicInteger();
			final FontCache cache = new FontCache(dir, new FontConverter() {
				@Override
				public String version() {
					return "concurrent";
				}

				@Override
				public void convert(final Path source, final Path target) throws IOException {
					calls.incrementAndGet();
					try {
						Thread.sleep(50);
					} catch (final InterruptedException ex) {
						Thread.currentThread().interrupt();
					}
					writeFakeTtf(target);
				}
			});
			final List<Future<Path>> futures = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				futures.add(pool.submit(() -> cache.getCachedFont(BRAVURA)));
			}
			Path expected = null;
			for (final Future<Path> future : futures) {
				final Path path = future.get();
				if (expected == null) {
					expected = path;
				}
				assertEquals(expected, path);
			}
			assertEquals(1, calls.get());
		} finally {
			pool.shutdownNow();
			deleteRecursively(dir);
		}
	}

	private static void writeFakeTtf(final Path target) throws IOException {
		final byte[] bytes = new byte[64];
		bytes[0] = 0;
		bytes[1] = 1;
		Files.write(target, bytes);
	}

	private static void deleteRecursively(final Path path) throws IOException {
		if (!Files.exists(path)) {
			return;
		}
		try (var stream = Files.walk(path)) {
			stream.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (final IOException e) {
					throw new RuntimeException(e);
				}
			});
		}
	}

}
