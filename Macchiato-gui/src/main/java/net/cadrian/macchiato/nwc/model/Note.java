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
package net.cadrian.macchiato.nwc.model;

import java.util.EnumSet;
import java.util.Set;

public class Note extends VisibleElement {

	private Duration duration;
	private boolean tie;
	private StemDirection stemDirection = StemDirection.AUTO;
	private Accidental accidental;
	private boolean courtesyAccidental;
	private final Set<Articulation> articulations = EnumSet.noneOf(Articulation.class);
	private BeamPosition beamPosition;
	private Integer stemLength = null;
	private SlurDirection slurDirection = SlurDirection.AUTO;
	private TieDirection tieDirection = TieDirection.AUTO;
	private int extraNoteSpace;

	public Note() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitNote(this);
	}

	public Duration getDuration() {
		return duration;
	}

	public void setDuration(final Duration duration) {
		this.duration = duration;
	}

	public boolean isTie() {
		return tie;
	}

	public void setTie(final boolean tie) {
		this.tie = tie;
	}

	public StemDirection getStemDirection() {
		return stemDirection;
	}

	public void setStemDirection(final StemDirection stemDirection) {
		this.stemDirection = stemDirection;
	}

	public Accidental getAccidental() {
		return accidental;
	}

	public void setAccidental(final Accidental accidental) {
		this.accidental = accidental;
	}

	public boolean isCourtesyAccidental() {
		return courtesyAccidental;
	}

	public void setCourtesyAccidental(final boolean courtesyAccidental) {
		this.courtesyAccidental = courtesyAccidental;
	}

	public void addArticulation(final Articulation articulation) {
		articulations.add(articulation);
	}

	public boolean isArticulation(final Articulation articulation) {
		return articulations.contains(articulation);
	}

	public void setBeamPosition(final BeamPosition beamPosition) {
		this.beamPosition = beamPosition;
	}

	public BeamPosition getBeamPosition() {
		return beamPosition;
	}

	public Integer getStemLength() {
		return stemLength;
	}

	public void setStemLength(final int stemLength) {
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

	public int getExtraNoteSpace() {
		return extraNoteSpace;
	}

	public void setExtraNoteSpace(final int extraNoteSpace) {
		this.extraNoteSpace = extraNoteSpace;
	}

	@Override
	public String toString() {
		return "Note [duration=" + duration + ", tie=" + tie + ", stemDirection=" + stemDirection + ", accidental="
				+ accidental + ", courtesyAccidental=" + courtesyAccidental + ", articulations=" + articulations
				+ ", beamPosition=" + beamPosition + ", stemLength=" + stemLength + ", slurDirection=" + slurDirection
				+ ", tieDirection=" + tieDirection + ", extraNoteSpace=" + extraNoteSpace + "]";
	}

}
