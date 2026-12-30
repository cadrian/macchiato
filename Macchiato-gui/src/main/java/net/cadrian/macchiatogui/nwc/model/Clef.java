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
package net.cadrian.macchiatogui.nwc.model;

public class Clef extends VisibleElement {

	private ClefType type = ClefType.TREBLE;
	private ClefOctaveShift octaveShift = ClefOctaveShift.NONE;

	// Natural notes (C=0, D=2, E=4, F=5, G=7, A=9, B=11)
	private static final int[] DIATONIC_TO_SEMITONE = { 0, 2, 4, 5, 7, 9, 11 };
	// Notes
	private static final char[] DIATONIC_NOTE_NAME = { 'C', 'D', 'E', 'F', 'G', 'A', 'B' };

	public Clef() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitClef(this);
	}

	public ClefType getType() {
		return type;
	}

	public void setType(final ClefType type) {
		this.type = type;
	}

	public ClefOctaveShift getOctaveShift() {
		return octaveShift;
	}

	public void setOctaveShift(final ClefOctaveShift octaveShift) {
		this.octaveShift = octaveShift;
	}

	public char getNoteName(final float position) {
		final int diatonicDegree = type.getPositionZero() + octaveShift.getShift() + (int) position;
		return DIATONIC_NOTE_NAME[Math.floorMod(diatonicDegree, 7)];
	}

	public int calculateMidiNote(final float position, final int alteration) {
		// 1. Global diatonic degree (C0 = 0, D0 = 1, ..., C4 = 28, B4 = 41)
		final int diatonicDegree = type.getPositionZero() + octaveShift.getShift() + (int) position;

		// 2. Note class (0=C, 1=D, 2=E, 3=F, 4=G, 5=A, 6=B) and octave (C4 = octave
		// 4)
		final int pitchClass = Math.floorMod(diatonicDegree, 7);
		final int octave = Math.floorDiv(diatonicDegree, 7);

		// 3. Base height in semi-tones (C = 0, C# = 1, D = 2...)
		final int baseSemitone = (octave + 1) * 12 + DIATONIC_TO_SEMITONE[pitchClass];

		return baseSemitone + alteration;
	}

	public int calculateMidiNoteAndUpdateKeySignature(final float position, final KeySignature barKeySignature,
			final Accidental accidental) {
		final char noteName = getNoteName(position);
		final int alteration;
		if (accidental == null) {
			final Accidental keyAccidental = barKeySignature.get(noteName);
			alteration = keyAccidental.getAlteration();
		} else {
			alteration = accidental.getAlteration();
			barKeySignature.set(noteName, accidental);
		}

		return calculateMidiNote(position, alteration);
	}

	@Override
	public String toString() {
		return "Clef [type=" + type + ", octaveShift=" + octaveShift + "]";
	}

}
