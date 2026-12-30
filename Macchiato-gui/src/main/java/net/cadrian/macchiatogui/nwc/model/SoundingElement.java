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
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public abstract class SoundingElement extends VisibleElement {

	private Duration duration;
	private final Set<Articulation> articulations = EnumSet.noneOf(Articulation.class);
	private final List<Boolean> ties = new ArrayList<>();
	private final List<Boolean> courtesyAccidentals = new ArrayList<>();
	private final List<Accidental> accidentals = new ArrayList<>();
	private StemDirection stemDirection = StemDirection.AUTO;
	private BeamPosition beamPosition;
	private Float stemLength = null;
	private SlurDirection slurDirection = SlurDirection.AUTO;
	private TieDirection tieDirection = TieDirection.AUTO;
	private boolean slur;
	private boolean tie;
	private float extraNoteSpace;
	private float extraDotSpacing;
	private float extraAccidentalSpace;
	private boolean noLegerLines;
	private String noteheadColor;
	private NoteheadShape noteheadShape = NoteheadShape.STANDARD;
	private boolean muted;
	private boolean articulationsOnStem;
	private LyricSyllableMode lyricSyllableMode = LyricSyllableMode.DEFAULT;
	private HairPin hairPin;

	public Duration getDuration() {
		return duration;
	}

	public void setDuration(final Duration duration) {
		this.duration = duration;
	}

	public void addArticulation(final Articulation articulation) {
		articulations.add(articulation);
	}

	public void removeArticulation(final Articulation articulation) {
		articulations.remove(articulation);
	}

	public boolean isArticulation(final Articulation articulation) {
		return articulations.contains(articulation);
	}

	public Set<Articulation> getArticulations() {
		return Collections.unmodifiableSet(articulations);
	}

	public boolean isGrace() {
		return articulations.contains(Articulation.GRACE);
	}

	public boolean isTie(final int index) {
		return index < ties.size() ? ties.get(index) : false;
	}

	public void setTie(final int index, final boolean tie) {
		if (index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		while (ties.size() < index) {
			ties.add(false);
		}
		ties.add(index, tie);
	}

	/**
	 * Replaces the tie flag at an existing note position without inserting
	 * (unlike {@link #setTie(int, boolean)}, which is an insert helper).
	 */
	public void replaceTie(final int index, final boolean tie) {
		while (ties.size() <= index) {
			ties.add(false);
		}
		ties.set(index, tie);
	}

	public boolean isTieEffective(final int index) {
		return tie || isTie(index);
	}

	public boolean hasAnyTie() {
		if (tie) {
			return true;
		}
		final int n = ties.size();
		for (int i = 0; i < n; i++) {
			if (ties.get(i)) {
				return true;
			}
		}
		if (this instanceof final Chord chord) {
			final int n2 = chord.getTies2Count();
			for (int i = 0; i < n2; i++) {
				if (chord.isTie2(i)) {
					return true;
				}
			}
		}
		return false;
	}

	public boolean isFullyTied() {
		final int n = getPositionCount();
		if (n == 0) {
			return false;
		}
		if (tie) {
			return true;
		}
		for (int i = 0; i < n; i++) {
			if (!isTie(i)) {
				return false;
			}
		}
		if (this instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				if (!chord.isTie2(i)) {
					return false;
				}
			}
		}
		return true;
	}

	public void setAllTies(final boolean tie) {
		this.tie = false;
		final int n = getPositionCount();
		for (int i = 0; i < n; i++) {
			replaceTie(i, tie);
		}
		if (this instanceof final Chord chord) {
			final int n2 = chord.getPosition2Count();
			for (int i = 0; i < n2; i++) {
				chord.replaceTie2(i, tie);
			}
		}
	}

	public Accidental getAccidental(final int index) {
		return index < accidentals.size() ? accidentals.get(index) : null;
	}

	public void setAccidental(final int index, final Accidental accidental) {
		if (index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		while (accidentals.size() < index) {
			accidentals.add(null);
		}
		accidentals.add(index, accidental);
	}

	/**
	 * Replaces the accidental at an existing notehead position without shifting
	 * sibling positions. Passing {@code null} removes the accidental and clears its
	 * courtesy flag while preserving the existing list shape.
	 */
	public void replaceAccidental(final int index, final Accidental accidental) {
		if (index < 0 || index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		if (index < accidentals.size()) {
			accidentals.set(index, accidental);
		} else if (accidental != null) {
			while (accidentals.size() < index) {
				accidentals.add(null);
			}
			accidentals.add(accidental);
		}
		if (accidental == null && index < courtesyAccidentals.size()) {
			courtesyAccidentals.set(index, false);
		}
	}

	public boolean isCourtesyAccidental(final int index) {
		return index < courtesyAccidentals.size() ? courtesyAccidentals.get(index) : false;
	}

	public void setCourtesyAccidental(final int index, final boolean courtesyAccidental) {
		if (index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		while (courtesyAccidentals.size() < index) {
			courtesyAccidentals.add(false);
		}
		courtesyAccidentals.add(index, courtesyAccidental);
	}

	/**
	 * Replaces the courtesy flag without shifting sibling positions; removes the
	 * flag when false and beyond the current list shape.
	 */
	public void replaceCourtesyAccidental(final int index, final boolean courtesyAccidental) {
		if (index < 0 || index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		if (index < courtesyAccidentals.size()) {
			courtesyAccidentals.set(index, courtesyAccidental);
		} else if (courtesyAccidental) {
			while (courtesyAccidentals.size() < index) {
				courtesyAccidentals.add(false);
			}
			courtesyAccidentals.add(true);
		}
	}

	public int getTiesCount() {
		return ties.size();
	}

	public void removeTie(final int index) {
		if (index < ties.size()) {
			ties.remove(index);
		}
	}

	public void insertTie(final int index, final boolean tie) {
		ties.add(index, tie);
	}

	public int getAccidentalsCount() {
		return accidentals.size();
	}

	public void removeAccidental(final int index) {
		if (index < accidentals.size()) {
			accidentals.remove(index);
		}
	}

	public void insertAccidental(final int index, final Accidental accidental) {
		accidentals.add(index, accidental);
	}

	public int getCourtesyAccidentalsCount() {
		return courtesyAccidentals.size();
	}

	public void removeCourtesyAccidental(final int index) {
		if (index < courtesyAccidentals.size()) {
			courtesyAccidentals.remove(index);
		}
	}

	public void insertCourtesyAccidental(final int index, final boolean courtesyAccidental) {
		courtesyAccidentals.add(index, courtesyAccidental);
	}

	public StemDirection getStemDirection() {
		return stemDirection;
	}

	public void setStemDirection(final StemDirection stemDirection) {
		this.stemDirection = stemDirection;
	}

	public void setBeamPosition(final BeamPosition beamPosition) {
		this.beamPosition = beamPosition;
	}

	public BeamPosition getBeamPosition() {
		return beamPosition;
	}

	public void setMuted(final boolean muted) {
		this.muted = muted;
	}

	public boolean isMuted() {
		return muted;
	}

	public boolean isArticulationsOnStem() {
		return articulationsOnStem;
	}

	public void setArticulationsOnStem(final boolean articulationsOnStem) {
		this.articulationsOnStem = articulationsOnStem;
	}

	public boolean isLyricNever() {
		return lyricSyllableMode == LyricSyllableMode.NEVER;
	}

	public void setLyricNever(final boolean lyricNever) {
		this.lyricSyllableMode = lyricNever ? LyricSyllableMode.NEVER : LyricSyllableMode.DEFAULT;
	}

	public LyricSyllableMode getLyricSyllableMode() {
		return lyricSyllableMode;
	}

	public void setLyricSyllableMode(final LyricSyllableMode mode) {
		lyricSyllableMode = mode == null ? LyricSyllableMode.DEFAULT : mode;
	}

	public HairPin getHairPin() {
		return hairPin;
	}

	public void setHairPin(final HairPin hairPin) {
		this.hairPin = hairPin;
	}

	public Float getStemLength() {
		return stemLength;
	}

	public void setStemLength(final Float stemLength) {
		this.stemLength = stemLength;
	}

	public SlurDirection getSlurDirection() {
		return slurDirection;
	}

	public void setSlurDirection(final SlurDirection slurDirection) {
		this.slurDirection = slurDirection;
	}

	public TieDirection getTieDirection() {
		return tieDirection;
	}

	public void setTieDirection(final TieDirection tieDirection) {
		this.tieDirection = tieDirection;
	}

	public boolean isSlur() {
		return slur;
	}

	public void setSlur(final boolean slur) {
		this.slur = slur;
	}

	public boolean isTie() {
		return tie;
	}

	public void setTie(final boolean tie) {
		this.tie = tie;
	}

	public float getExtraNoteSpace() {
		return extraNoteSpace;
	}

	public void setExtraNoteSpace(final float extraNoteSpace) {
		this.extraNoteSpace = extraNoteSpace;
	}

	public float getExtraDotSpacing() {
		return extraDotSpacing;
	}

	public void setExtraDotSpacing(final float extraDotSpacing) {
		this.extraDotSpacing = extraDotSpacing;
	}

	public float getExtraAccidentalSpace() {
		return extraAccidentalSpace;
	}

	public void setExtraAccidentalSpace(final float extraAccidentalSpace) {
		this.extraAccidentalSpace = extraAccidentalSpace;
	}

	public boolean isNoLegerLines() {
		return noLegerLines;
	}

	public void setNoLegerLines(final boolean noLegerLines) {
		this.noLegerLines = noLegerLines;
	}

	public String getNoteheadColor() {
		return noteheadColor;
	}

	public void setNoteheadColor(final String noteheadColor) {
		this.noteheadColor = noteheadColor;
	}

	public NoteheadShape getNoteheadShape() {
		return noteheadShape;
	}

	public void setNoteheadShape(final NoteheadShape noteheadShape) {
		this.noteheadShape = noteheadShape == null ? NoteheadShape.STANDARD : noteheadShape;
	}

	@Override
	public String toString() {
		return "SoundingElement [duration=" + duration + ", articulations=" + articulations + ", ties=" + ties
				+ ", courtesyAccidentals=" + courtesyAccidentals + ", accidentals=" + accidentals + ", stemDirection="
				+ stemDirection + ", beamPosition=" + beamPosition + ", stemLength=" + stemLength + ", slur=" + slur
				+ ", slurDirection=" + slurDirection + ", tie=" + tie + ", tieDirection=" + tieDirection
				+ ", extraNoteSpace=" + extraNoteSpace + ", extraDotSpacing=" + extraDotSpacing
				+ ", extraAccidentalSpace=" + extraAccidentalSpace + ", noLegerLines=" + noLegerLines
				+ ", noteheadColor=" + noteheadColor + ", noteheadShape=" + noteheadShape + "]";
	}

}
