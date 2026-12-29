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
package net.cadrian.macchiatogui.gui.editor;

import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;

import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;

/**
 * Per-staff binary-search cache of the effective clef and key signature at any
 * staff-local X position.
 */
final class StaffClefKeyCache {

	record CurrentClefKey(ClefElement clef, KeySignatureElement key) {
	}

	private final double[] positions;
	private final CurrentClefKey[] states;

	StaffClefKeyCache(final double[] positions, final CurrentClefKey[] states) {
		this.positions = positions;
		this.states = states;
	}

	CurrentClefKey lookupClefKey(final double staffLocalX) {
		if (positions == null || positions.length == 0) {
			return new CurrentClefKey(null, null);
		}
		final int i = Arrays.binarySearch(positions, staffLocalX);
		if (i >= 0) {
			return states[i];
		}
		final int insertion = -i - 1;
		if (insertion == 0) {
			return new CurrentClefKey(null, null);
		}
		return states[insertion - 1];
	}

	static StaffClefKeyCache build(final List<MusicalElement> elements) {
		final TreeMap<Double, CurrentClefKey> changes = new TreeMap<>();
		ClefElement lastClef = null;
		KeySignatureElement lastKey = null;
		for (final MusicalElement element : elements) {
			for (final MusicalEvent event : element.getElementsToDraw()) {
				if (event instanceof final ClefElement clef) {
					lastClef = clef;
					changes.put(clef.getPosition(), new CurrentClefKey(lastClef, lastKey));
				} else if (event instanceof final KeySignatureElement key) {
					lastKey = key;
					changes.put(key.getPosition(), new CurrentClefKey(lastClef, lastKey));
				}
			}
		}
		final double[] positions = new double[changes.size()];
		final CurrentClefKey[] states = new CurrentClefKey[changes.size()];
		int i = 0;
		for (final var entry : changes.entrySet()) {
			positions[i] = entry.getKey();
			states[i] = entry.getValue();
			i++;
		}
		return new StaffClefKeyCache(positions, states);
	}

}
