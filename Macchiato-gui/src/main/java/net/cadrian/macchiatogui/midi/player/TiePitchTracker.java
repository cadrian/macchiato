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
package net.cadrian.macchiatogui.midi.player;

import java.util.HashMap;
import java.util.Map;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.KeySignature;

/**
 * Resolves sounding pitch while carrying an accidental across a tie into a new
 * bar. An explicit accidental on the continuation always wins.
 */
final class TiePitchTracker {

	private record NoteKey(float position, boolean secondary) {
	}

	private Map<NoteKey, Integer> pendingAlterations = Map.of();
	private Map<NoteKey, Integer> nextAlterations = Map.of();

	void beginElement() {
		nextAlterations = new HashMap<>();
	}

	int resolve(final Clef clef, final KeySignature barKeySignature, final float position,
			final Accidental accidental, final boolean secondary, final boolean tie) {
		final char noteName = clef.getNoteName(position);
		final int alteration;
		if (accidental != null) {
			alteration = accidental.getAlteration();
			barKeySignature.set(noteName, accidental);
		} else {
			final NoteKey key = new NoteKey(position, secondary);
			final Integer carried = pendingAlterations.get(key);
			alteration = carried != null ? carried : barKeySignature.get(noteName).getAlteration();
		}
		if (tie) {
			nextAlterations.put(new NoteKey(position, secondary), alteration);
		}
		return clef.calculateMidiNote(position, alteration);
	}

	void endElement() {
		pendingAlterations = nextAlterations;
		nextAlterations = Map.of();
	}

	void breakTies() {
		pendingAlterations = Map.of();
		nextAlterations = Map.of();
	}

}
