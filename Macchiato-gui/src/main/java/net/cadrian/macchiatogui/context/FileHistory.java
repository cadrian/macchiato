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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FileHistory {

	public static final int MAX_ENTRIES = 20;

	private static final Logger LOGGER = LoggerFactory.getLogger(FileHistory.class);

	private final List<Path> files = new ArrayList<>();

	public static FileHistory load(final ApplicationOptions options) {
		final FileHistory result = new FileHistory();
		result.loadEntries(options.getCollection(ApplicationOptions.FILE_HISTORY));
		return result;
	}

	void loadEntries(final String[] entries) {
		files.clear();
		if (entries == null) {
			return;
		}
		final Set<Path> seen = new HashSet<>();
		for (final String entry : entries) {
			if (entry == null || entry.isBlank()) {
				continue;
			}
			final Path path;
			try {
				path = normalize(Paths.get(entry));
			} catch (final InvalidPathException e) {
				LOGGER.debug("Ignoring invalid file history entry: {}", entry, e);
				continue;
			}
			if (seen.add(path)) {
				files.add(path);
			}
		}
		trim();
	}

	public List<Path> getFiles() {
		return List.copyOf(files);
	}

	public boolean add(final Path path) {
		if (path == null) {
			return false;
		}
		final Path normalized = normalize(path);
		if (!files.isEmpty() && files.get(0).equals(normalized)) {
			return false;
		}
		files.remove(normalized);
		files.add(0, normalized);
		trim();
		return true;
	}

	public boolean remove(final Collection<Path> paths) {
		if (paths == null || paths.isEmpty()) {
			return false;
		}
		final Set<Path> toRemove = new HashSet<>();
		for (final Path path : paths) {
			if (path != null) {
				toRemove.add(normalize(path));
			}
		}
		return !toRemove.isEmpty() && files.removeIf(toRemove::contains);
	}

	public boolean clear() {
		if (files.isEmpty()) {
			return false;
		}
		files.clear();
		return true;
	}

	public void save(final ApplicationOptions options) {
		options.setCollection(ApplicationOptions.FILE_HISTORY,
				files.stream().map(Path::toString).toArray(String[]::new));
		try {
			options.save();
		} catch (final IOException e) {
			LOGGER.warn("Could not save file history", e);
		}
	}

	private void trim() {
		while (files.size() > MAX_ENTRIES) {
			files.remove(files.size() - 1);
		}
	}

	private static Path normalize(final Path path) {
		return path.toAbsolutePath().normalize();
	}

}
