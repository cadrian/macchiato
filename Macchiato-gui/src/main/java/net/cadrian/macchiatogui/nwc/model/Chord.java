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

import java.util.ArrayList;
import java.util.List;

public class Chord extends SoundingElement {

	private Duration duration2;
	private final List<Float> positions2 = new ArrayList<>();
	private final List<Boolean> ties2 = new ArrayList<>();
	private final List<Boolean> courtesyAccidentals2 = new ArrayList<>();
	private final List<Accidental> accidentals2 = new ArrayList<>();

	public Chord() {
	}

	/**
	 * Builds a chord from a single note, preserving every note property that a
	 * chord shares. Used when an edit turns a lone note into a two-note chord.
	 */
	public Chord(final Note note) {
		copy(note); // visibility, color, positions
		setDuration(note.getDuration());
		for (final Articulation articulation : note.getArticulations()) {
			addArticulation(articulation);
		}
		setStemDirection(note.getStemDirection());
		setBeamPosition(note.getBeamPosition());
		if (note.getStemLength() != null) {
			setStemLength(note.getStemLength());
		}
		setSlurDirection(note.getSlurDirection());
		setTieDirection(note.getTieDirection());
		setSlur(note.isSlur());
		setTie(note.isTie());
		setExtraNoteSpace(note.getExtraNoteSpace());
		setExtraDotSpacing(note.getExtraDotSpacing());
		setExtraAccidentalSpace(note.getExtraAccidentalSpace());
		setNoLegerLines(note.isNoLegerLines());
		setNoteheadColor(note.getNoteheadColor());
		setNoteheadShape(note.getNoteheadShape());
		setMuted(note.isMuted());
		setArticulationsOnStem(note.isArticulationsOnStem());
		setLyricSyllableMode(note.getLyricSyllableMode());
		setHairPin(note.getHairPin());

		final int n = note.getPositionCount();
		for (int i = 0; i < n; i++) {
			setTie(i, note.isTie(i));
			setAccidental(i, note.getAccidental(i));
			setCourtesyAccidental(i, note.isCourtesyAccidental(i));
		}
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitChord(this);
	}

	public Duration getDuration2() {
		return duration2;
	}

	public void setDuration2(final Duration duration2) {
		this.duration2 = duration2;
	}

	@Override
	protected int maxPositionSize() {
		return Integer.MAX_VALUE;
	}

	public float getPosition2(final int index) {
		return index < positions2.size() ? positions2.get(index) : 0;
	}

	public void setPosition2(final int index, final float position) {
		while (positions2.size() < index) {
			positions2.add(0.0f);
		}
		positions2.add(index, position);
	}

	public int getPosition2Count() {
		return positions2.size();
	}

	public void addFirstNote(final float position, final Accidental accidental) {
		final int index = getPositionCount();
		setPosition(index, position);
		setTie(index, false);
		setAccidental(index, accidental);
		setCourtesyAccidental(index, false);
	}

	public void addSecondNote(final float position, final Accidental accidental) {
		insertSecondNote(positions2.size(), position, accidental, false, false);
	}

	public void insertSecondNote(final int index, final float position, final Accidental accidental, final boolean tie,
			final boolean courtesyAccidental) {
		normalizeSecondaryLists();
		positions2.add(index, position);
		ties2.add(index, tie);
		accidentals2.add(index, accidental);
		courtesyAccidentals2.add(index, courtesyAccidental);
	}

	public void removeSecondNote(final int index) {
		normalizeSecondaryLists();
		positions2.remove(index);
		ties2.remove(index);
		accidentals2.remove(index);
		courtesyAccidentals2.remove(index);
	}

	private void normalizeSecondaryLists() {
		while (ties2.size() < positions2.size()) {
			ties2.add(false);
		}
		while (accidentals2.size() < positions2.size()) {
			accidentals2.add(null);
		}
		while (courtesyAccidentals2.size() < positions2.size()) {
			courtesyAccidentals2.add(false);
		}
	}

	public void insertFirstNote(final int index, final float position, final Accidental accidental, final boolean tie,
			final boolean courtesyAccidental) {
		insertPosition(index, position);
		insertTie(index, tie);
		insertAccidental(index, accidental);
		insertCourtesyAccidental(index, courtesyAccidental);
	}

	public void removeFirstNote(final int index) {
		removePosition(index);
		removeTie(index);
		removeAccidental(index);
		removeCourtesyAccidental(index);
	}

	public int getTies2Count() {
		return ties2.size();
	}

	public int getAccidentals2Count() {
		return accidentals2.size();
	}

	public int getCourtesyAccidentals2Count() {
		return courtesyAccidentals2.size();
	}

	public boolean isTie2(final int index) {
		return index < ties2.size() ? ties2.get(index) : false;
	}

	public boolean isTie2Effective(final int index) {
		return isTie() || isTie2(index);
	}

	public void setTie2(final int index, final boolean tie) {
		ties2.add(index, tie);
	}

	/**
	 * Replaces the tie flag at an existing second-stem note position without
	 * inserting.
	 */
	public void replaceTie2(final int index, final boolean tie) {
		while (ties2.size() <= index) {
			ties2.add(false);
		}
		ties2.set(index, tie);
	}

	public Accidental getAccidental2(final int index) {
		return index < accidentals2.size() ? accidentals2.get(index) : null;
	}

	public void setAccidental2(final int index, final Accidental accidental) {
		while (accidentals2.size() < index) {
			accidentals2.add(null);
		}
		accidentals2.add(index, accidental);
	}

	/**
	 * Replaces the second-voice accidental at an existing position without shifting
	 * sibling positions; {@code null} removes it and clears courtesy.
	 */
	public void replaceAccidental2(final int index, final Accidental accidental) {
		if (index < 0) {
			throw new IllegalStateException("too many positions");
		}
		if (index < accidentals2.size()) {
			accidentals2.set(index, accidental);
		} else if (accidental != null) {
			while (accidentals2.size() < index) {
				accidentals2.add(null);
			}
			accidentals2.add(accidental);
		}
		if (accidental == null && index < courtesyAccidentals2.size()) {
			courtesyAccidentals2.set(index, false);
		}
	}

	public boolean isCourtesyAccidental2(final int index) {
		return index < courtesyAccidentals2.size() ? courtesyAccidentals2.get(index) : false;
	}

	public void setCourtesyAccidental2(final int index, final boolean courtesyAccidental) {
		while (courtesyAccidentals2.size() < index) {
			courtesyAccidentals2.add(false);
		}
		courtesyAccidentals2.add(index, courtesyAccidental);
	}

	public void replaceCourtesyAccidental2(final int index, final boolean courtesyAccidental) {
		if (index < 0) {
			throw new IllegalStateException("too many positions");
		}
		if (index < courtesyAccidentals2.size()) {
			courtesyAccidentals2.set(index, courtesyAccidental);
		} else if (courtesyAccidental) {
			while (courtesyAccidentals2.size() < index) {
				courtesyAccidentals2.add(false);
			}
			courtesyAccidentals2.add(true);
		}
	}

	@Override
	public String toString() {
		return "Chord [duration2=" + duration2 + ", positions2=" + positions2 + ", ties2=" + ties2
				+ ", courtesyAccidentals2=" + courtesyAccidentals2 + ", accidentals2=" + accidentals2 + ", "
				+ super.toString() + "]";
	}

}
