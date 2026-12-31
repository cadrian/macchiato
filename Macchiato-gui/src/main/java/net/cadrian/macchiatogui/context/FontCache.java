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

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Per-user cache of derived fonts converted from bundled OTF/CFF resources.
 * Converted files are never placed in the application's resources or the
 * repository.
 */
public final class FontCache {

	private static final Logger LOGGER = LoggerFactory.getLogger(FontCache.class);
	private static final Map<Path, Object> LOCKS = new ConcurrentHashMap<>();

	private final Path cacheDir;
	private final FontConverter converter;

	public FontCache(final Path cacheDir, final FontConverter converter) {
		this.cacheDir = cacheDir;
		this.converter = converter;
	}

	public static FontCache createDefault() {
		return new FontCache(defaultCacheDir(), new PythonFontToolsConverter());
	}

	private static Path defaultCacheDir() {
		final String xdg = System.getenv("XDG_CACHE_HOME");
		if (xdg != null && !xdg.isBlank()) {
			return Path.of(xdg, "macchiato-gui", "fonts");
		}
		return Path.of(System.getProperty("user.home"), ".cache", "macchiato-gui", "fonts");
	}

	/**
	 * Returns the cached TTF path for a classpath font resource, converting and
	 * caching it on first use. Returns {@code null} if the resource is unavailable
	 * or conversion fails.
	 */
	public Path tryGetCachedFont(final String resourcePath) {
		try {
			return getCachedFont(resourcePath);
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("Could not prepare cached font {}", resourcePath, e);
			return null;
		}
	}

	public Path getCachedFont(final String resourcePath) throws IOException {
		try (InputStream source = FontCache.class.getResourceAsStream(resourcePath)) {
			if (source == null) {
				throw new IOException("Missing font resource " + resourcePath);
			}
			final byte[] bytes = source.readAllBytes();
			final String hash = hash(bytes);
			final String base = Path.of(resourcePath).getFileName().toString().replaceAll("[^A-Za-z0-9]+", "_");
			final String name = base + "-" + hash.substring(0, 16) + "-v" + converter.version() + ".ttf";
			final Path target = cacheDir.resolve(name);
			final Object lock = LOCKS.computeIfAbsent(target, k -> new Object());
			synchronized (lock) {
				if (isValidTtf(target)) {
					return target;
				}
				Files.createDirectories(cacheDir);
				Files.deleteIfExists(target);
				final Path sourceTemp = Files.createTempFile(cacheDir, ".macchiato-font-", ".src");
				final Path targetTemp = Files.createTempFile(cacheDir, ".macchiato-font-", ".ttf");
				try {
					Files.write(sourceTemp, bytes);
					converter.convert(sourceTemp, targetTemp);
					if (!isValidTtf(targetTemp)) {
						throw new IOException("Converter produced an invalid TTF for " + resourcePath);
					}
					try {
						Files.move(targetTemp, target, StandardCopyOption.REPLACE_EXISTING,
								StandardCopyOption.ATOMIC_MOVE);
					} catch (final AtomicMoveNotSupportedException e) {
						Files.move(targetTemp, target, StandardCopyOption.REPLACE_EXISTING);
					}
				} finally {
					Files.deleteIfExists(sourceTemp);
					Files.deleteIfExists(targetTemp);
				}
				return target;
			}
		}
	}

	private static boolean isValidTtf(final Path path) {
		try {
			if (!Files.isRegularFile(path) || Files.size(path) < 12) {
				return false;
			}
			try (InputStream stream = Files.newInputStream(path)) {
				final byte[] header = stream.readNBytes(4);
				return header.length == 4 && header[0] == 0 && header[1] == 1 && header[2] == 0 && header[3] == 0;
			}
		} catch (final IOException e) {
			return false;
		}
	}

	private static String hash(final byte[] bytes) throws IOException {
		try {
			final MessageDigest digest = MessageDigest.getInstance("SHA-256");
			final byte[] value = digest.digest(bytes);
			final StringBuilder result = new StringBuilder(value.length * 2);
			for (final byte b : value) {
				result.append(String.format(Locale.ROOT, "%02x", b));
			}
			return result.toString();
		} catch (final NoSuchAlgorithmException e) {
			throw new IOException("SHA-256 unavailable", e);
		}
	}

}
