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
package net.cadrian.macchiatogui.gui.editor.element;

import java.util.List;

/**
 * Slur or tie between a source element and the next sounding element.
 * <p>
 * Direction rules (Gould, "Behind Bars"):
 * <ul>
 * <li>forced direction (Opts Slur/Tie=Upward/Downward) always wins;
 * <li>otherwise the arc goes on the side opposite the stem (stem up → arc
 * below, stem down → arc above); for beamed groups the effective group stem
 * direction is used, so the arc is drawn outside the beam;
 * <li>for stemless notes (whole notes), notes at or above the middle line get
 * the arc below, notes below get it above.
 * </ul>
 */
public class SlurTieArc {

	public enum Type {
		SLUR, TIE
	}

	/**
	 * Notehead anchor: staff position (pitch relative to the middle line) and the
	 * drawn notehead center (x offset within the element, absolute y).
	 */
	static class Anchor {

		final float position;
		final double cx;
		final double cy;
		final double noteheadWidth;

		Anchor(final float position, final double cx, final double cy, final double noteheadWidth) {
			this.position = position;
			this.cx = cx;
			this.cy = cy;
			this.noteheadWidth = noteheadWidth;
		}

	}

	private final Type type;
	private final Boolean forcedAbove;
	private final boolean grace;
	private final Boolean sourceStemUp; // null if stemless
	private final float sourceExtremePosition;
	private final List<Float> tiePositions; // null for SLUR, null for TIE = all positions
	private final PositionedMusicalElement source;
	private final List<PositionedMusicalElement> chainElements;
	private final ClefElement tieBreakClef; // null = no clef between source and target

	public SlurTieArc(final Type type, final Boolean forcedAbove, final Boolean sourceStemUp,
			final float sourceExtremePosition, final List<Float> tiePositions, final PositionedMusicalElement source,
			final List<PositionedMusicalElement> chainElements) {
		this(type, forcedAbove, sourceStemUp, sourceExtremePosition, tiePositions, source, chainElements, false, null);
	}

	public SlurTieArc(final Type type, final Boolean forcedAbove, final Boolean sourceStemUp,
			final float sourceExtremePosition, final List<Float> tiePositions, final PositionedMusicalElement source,
			final List<PositionedMusicalElement> chainElements, final boolean grace) {
		this(type, forcedAbove, sourceStemUp, sourceExtremePosition, tiePositions, source, chainElements, grace, null);
	}

	public SlurTieArc(final Type type, final Boolean forcedAbove, final Boolean sourceStemUp,
			final float sourceExtremePosition, final List<Float> tiePositions, final PositionedMusicalElement source,
			final List<PositionedMusicalElement> chainElements, final boolean grace, final ClefElement tieBreakClef) {
		this.type = type;
		this.forcedAbove = forcedAbove;
		this.grace = grace;
		this.sourceStemUp = sourceStemUp;
		this.sourceExtremePosition = sourceExtremePosition;
		this.tiePositions = tiePositions;
		this.source = source;
		this.chainElements = chainElements;
		this.tieBreakClef = tieBreakClef;
	}

	public Type getType() {
		return type;
	}

	public PositionedMusicalElement getSource() {
		return source;
	}

	/**
	 * Automatic direction: opposite the stem when the source has a stem; otherwise
	 * pitch-based (at or above the middle line → below).
	 */
	static boolean computeAbove(final Boolean forcedAbove, final Boolean stemUp, final float extremePosition) {
		if (forcedAbove != null) {
			return forcedAbove;
		}
		if (stemUp != null) {
			return !stemUp;
		}
		return extremePosition < 0;
	}

	boolean isAbove() {
		if (grace) {
			// NWC draws the grace slur beyond the grace beam: above it if the
			// beam goes up, below it if it goes down; forced direction wins,
			// stemless graces default to below
			if (forcedAbove != null) {
				return forcedAbove;
			}
			if (sourceStemUp != null) {
				return sourceStemUp;
			}
			return false;
		}
		return computeAbove(forcedAbove, sourceStemUp, sourceExtremePosition);
	}

	boolean isGrace() {
		return grace;
	}

	/** Geometry scale of the arc (grace slurs are drawn smaller). */
	double getScale() {
		return grace ? NoteHeadItem.GRACE_SCALE : 1;
	}

	boolean isAllPositions() {
		return type == Type.TIE && tiePositions == null;
	}

	ClefElement getTieBreakClef() {
		return tieBreakClef;
	}

	/** Staff positions concerned by this arc (null = every position). */
	List<Float> getTiePositions() {
		return tiePositions;
	}

	/** All elements spanned by the arc, layout-ordered (source first). */
	List<PositionedMusicalElement> getChainElements() {
		return chainElements;
	}

}
