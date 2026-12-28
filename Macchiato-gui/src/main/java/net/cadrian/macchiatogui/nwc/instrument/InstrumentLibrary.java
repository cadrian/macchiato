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
package net.cadrian.macchiatogui.nwc.instrument;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Application-wide predefined instrument library loaded from the bundled
 * General MIDI tree and optional user {@code .nwcitree} files.
 */
public final class InstrumentLibrary {

	private static final Logger LOGGER = LoggerFactory.getLogger(InstrumentLibrary.class);

	public static final String BUNDLED_GENERAL_MIDI = "/instruments/general-midi.nwcitree";

	private final List<InstrumentDefinition> definitions;

	private InstrumentLibrary(final List<InstrumentDefinition> definitions) {
		this.definitions = List.copyOf(definitions);
	}

	/**
	 * Loads the active predefined-instrument tree. When no active file is
	 * configured, or the active file cannot be read, falls back to the bundled
	 * General MIDI tree.
	 */
	public static InstrumentLibrary load(final Path activeFile) {
		if (activeFile != null && Files.isRegularFile(activeFile)) {
			try {
				return new InstrumentLibrary(NwcitreeParser.parse(activeFile));
			} catch (final IOException | RuntimeException e) {
				LOGGER.warn("Could not load active instrument tree {}, falling back to General MIDI", activeFile, e);
			}
		} else if (activeFile != null) {
			LOGGER.warn("Active instrument tree {} is missing, falling back to General MIDI", activeFile);
		}
		try {
			return new InstrumentLibrary(NwcitreeParser.parseResource(BUNDLED_GENERAL_MIDI));
		} catch (final IOException | RuntimeException e) {
			LOGGER.error("Could not load bundled instrument tree", e);
			return new InstrumentLibrary(List.of());
		}
	}

	public List<InstrumentDefinition> getDefinitions() {
		return definitions;
	}

}
