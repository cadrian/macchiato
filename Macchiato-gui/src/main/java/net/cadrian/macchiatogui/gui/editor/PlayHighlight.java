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

import java.awt.Rectangle;
import java.util.List;

import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;

/**
 * Pure geometry and set-diff helpers for play-highlight dirty-rect computation.
 * No Swing, no font, no Graphics2D — unit-testable with primitives.
 */
final class PlayHighlight {

	static final int NO_BAR = -1;

	private PlayHighlight() {
		throw new IllegalStateException("no instance");
	}

	/**
	 * Whether an element (or its beam/tuplet group) intersects the clip and must be
	 * drawn.
	 *
	 * @param spanX0       element left (component space)
	 * @param spanX1       element right (component space)
	 * @param groupSpanX0  group left, or NaN if no group
	 * @param groupSpanX1  group right, or NaN if no group
	 * @param clip         the current clip bounds (component space), may be null
	 */
	public static boolean elementNeeded(final double spanX0, final double spanX1,
			final double groupSpanX0, final double groupSpanX1, final Rectangle clip) {
		if (clip == null) {
			return true;
		}
		final double x0 = Double.isNaN(groupSpanX0) ? spanX0 : Math.min(spanX0, groupSpanX0);
		final double x1 = Double.isNaN(groupSpanX1) ? spanX1 : Math.max(spanX1, groupSpanX1);
		return x1 >= clip.x && x0 <= clip.x + clip.width;
	}

	/**
	 * Whether an element (and its groups) lie entirely to the right of the clip,
	 * meaning the caller can break the paint loop.
	 */
	public static boolean canBreak(final double spanX0, final double groupSpanX0, final Rectangle clip) {
		if (clip == null) {
			return false;
		}
		final double x0 = Double.isNaN(groupSpanX0) ? spanX0 : Math.min(spanX0, groupSpanX0);
		return x0 > clip.x + clip.width;
	}

	/**
	 * Compute the first tile x position for staff-line tiling, given the clip.
	 *
	 * @param staffLocalClipX  clip.x - staff.sx (component → staff-local)
	 * @param tileWidth        width of one glyph tile
	 * @param marginStart      staff's left margin (pixels)
	 * @return first tile x (staff-local) to draw
	 */
	public static double staffLineTileStart(final double staffLocalClipX, final double tileWidth,
			final double marginStart) {
		if (staffLocalClipX <= marginStart) {
			return marginStart;
		}
		final int n = (int) Math.floor((staffLocalClipX - marginStart) / tileWidth);
		return marginStart + n * tileWidth;
	}

	/**
	 * Compute the last tile x position for staff-line tiling.
	 *
	 * @param staffLocalClipRight  clip.x + clip.width - staff.sx
	 * @param tileWidth           width of one glyph tile
	 * @return last tile x (staff-local) to draw
	 */
	public static double staffLineTileEnd(final double staffLocalClipRight, final double tileWidth) {
		return staffLocalClipRight + tileWidth;
	}

	/**
	 * Build a padded dirty rectangle from an element's span.
	 *
	 * @param x0       element left (component space)
	 * @param x1       element right (component space)
	 * @param staffY   staff top (component space)
	 * @param staffH   staff height
	 * @param pad      extra pixels on each side
	 */
	public static Rectangle dirtyRect(final double x0, final double x1,
			final double staffY, final int staffH, final double pad) {
		final int rx = (int) Math.floor(x0 - pad);
		final int ry = (int) Math.floor(staffY);
		final int rw = (int) Math.ceil(x1 + pad) - rx;
		return new Rectangle(rx, ry, rw, staffH);
	}

	/**
	 * Union two rectangles, handling null.
	 */
	public static Rectangle union(final Rectangle a, final Rectangle b) {
		if (a == null) {
			return b;
		}
		if (b == null) {
			return a;
		}
		return a.union(b);
	}

	/**
	 * Compute the X-span of a beam or tuplet group.
	 *
	 * @param group  the group (may be null)
	 * @param zoom  current zoom
	 * @return [left, right] or NaN if group is null/empty
	 */
	public static double[] groupSpan(final MusicalElementsGroup group, final double zoom) {
		if (group == null || group.getGroupCount() == 0) {
			return new double[] { Double.NaN, Double.NaN };
		}
		final PositionedMusicalElement first = group.getNote(0);
		final PositionedMusicalElement last = group.getNote(group.getGroupCount() - 1);
		return new double[] {
				first.getPosition(),
				last.getPosition() + last.getPreferredWidth(zoom)
		};
	}

	/**
	 * Compute the union X-span of beam and tuplet groups for an element.
	 *
	 * @param elt  the element
	 * @param zoom current zoom
	 * @return [left, right]; if no groups, returns the element's own span
	 */
	public static double[] elementOrGroupSpan(final MusicalEvent elt, final double zoom) {
		final double ownX0 = elt.getPosition();
		final double ownX1 = elt instanceof MusicalElement
				? ((MusicalElement) elt).getDrawMaxX(zoom)
				: elt.getPosition() + elt.getPreferredWidth(zoom);

		double x0 = ownX0;
		double x1 = ownX1;

		if (elt instanceof PositionedMusicalElement) {
			final PositionedMusicalElement pme = (PositionedMusicalElement) elt;
			final double[] beamSpan = groupSpan(pme.getBeamGroup(), zoom);
			if (!Double.isNaN(beamSpan[0])) {
				x0 = Math.min(x0, beamSpan[0]);
				x1 = Math.max(x1, beamSpan[1]);
			}
			final double[] tupletSpan = groupSpan(pme.getTupletGroup(), zoom);
			if (!Double.isNaN(tupletSpan[0])) {
				x0 = Math.min(x0, tupletSpan[0]);
				x1 = Math.max(x1, tupletSpan[1]);
			}
		}

		return new double[] { x0, x1 };
	}

	/**
	 * Compute the group span for clip culling (includes beam + tuplet).
	 */
	public static double[] cullingGroupSpan(final MusicalEvent elt, final double zoom) {
		if (elt instanceof PositionedMusicalElement) {
			final PositionedMusicalElement pme = (PositionedMusicalElement) elt;
			final double[] beamSpan = groupSpan(pme.getBeamGroup(), zoom);
			final double[] tupletSpan = groupSpan(pme.getTupletGroup(), zoom);
			final double x0;
			final double x1;
			if (!Double.isNaN(beamSpan[0]) && !Double.isNaN(tupletSpan[0])) {
				x0 = Math.min(beamSpan[0], tupletSpan[0]);
				x1 = Math.max(beamSpan[1], tupletSpan[1]);
			} else if (!Double.isNaN(beamSpan[0])) {
				x0 = beamSpan[0];
				x1 = beamSpan[1];
			} else if (!Double.isNaN(tupletSpan[0])) {
				x0 = tupletSpan[0];
				x1 = tupletSpan[1];
			} else {
				return new double[] { Double.NaN, Double.NaN };
			}
			return new double[] { x0, x1 };
		}
		return new double[] { Double.NaN, Double.NaN };
	}

	/**
	 * Whether a note start is in the jump zone (right third or beyond).
	 * 
	 * @param noteX    note start X (component space)
	 * @param visible  current viewport visible rect, may be null
	 * @return true if noteX >= visible.x + (visible.width * 2) / 3
	 */
	static boolean inJumpZone(final double noteX, final Rectangle visible) {
		if (visible == null || visible.width <= 0) {
			return false;
		}
		return noteX >= visible.x + (visible.width * 2.0) / 3.0;
	}

	/**
	 * Compute the new view X position for a jump (2/3 advance).
	 * 
	 * @param visible  current viewport visible rect
	 * @return viewX + (visible.width * 2) / 3
	 */
	static int advancedViewX(final Rectangle visible) {
		return visible.x + (visible.width * 2) / 3;
	}

	/**
	 * Clamp view position to valid range.
	 * 
	 * @param viewX    desired view X
	 * @param viewY    desired view Y
	 * @param prefW    preferred width
	 * @param prefH    preferred height
	 * @param visW     visible width
	 * @param visH     visible height
	 * @return new Point clamped to [0, max(0, prefW-visW)] x [0, max(0, prefH-visH)]
	 */
	static java.awt.Point clampView(final int viewX, final int viewY, final int prefW, final int prefH,
			final int visW, final int visH) {
		final int maxX = Math.max(0, prefW - visW);
		final int maxY = Math.max(0, prefH - visH);
		return new java.awt.Point(Math.max(0, Math.min(viewX, maxX)), Math.max(0, Math.min(viewY, maxY)));
	}

	/**
	 * Skip barX <= 0; first index with viewX <= barX < viewX+viewW; else NO_BAR.
	 */
	static int firstOnScreenBarIndex(final List<Double> bars, final int viewX, final int viewW) {
		if (bars == null || bars.isEmpty()) {
			return NO_BAR;
		}
		final int limit = viewX + viewW;
		for (int i = 0; i < bars.size(); i++) {
			final double barX = bars.get(i);
			if (barX > 0 && barX >= viewX && barX < limit) {
				return i;
			}
		}
		return NO_BAR;
	}

	/**
	 * Skip barX <= 0; last index with barX <= viewX; else NO_BAR.
	 */
	static int owningBarIndex(final List<Double> bars, final int viewX) {
		if (bars == null || bars.isEmpty()) {
			return NO_BAR;
		}
		int result = NO_BAR;
		for (int i = 0; i < bars.size(); i++) {
			final double barX = bars.get(i);
			if (barX > 0 && barX <= viewX) {
				result = i;
			}
		}
		return result;
	}

	/**
	 * Pick bar index: first on-screen, else owning, else NO_BAR.
	 */
	static int pickBarIndex(final List<Double> bars, final int viewX, final int viewW) {
		int idx = firstOnScreenBarIndex(bars, viewX, viewW);
		if (idx == NO_BAR) {
			idx = owningBarIndex(bars, viewX);
		}
		return idx;
	}

	/**
	 * Restore view X so the chosen bar stays at the same screen offset.
	 * 
	 * @param oldViewX  view X before relayout
	 * @param oldBarX   bar X before relayout (meaningful if bar index was valid)
	 * @param newBarX   bar X after relayout
	 * @return new view X rounded to integer
	 */
	static int restoreViewX(final int oldViewX, final double oldBarX, final double newBarX) {
		return (int) Math.round(newBarX - oldBarX + oldViewX);
	}

	/**
	 * Compute restored Y position after staff Y changes.
	 * 
	 * @param yInStaff  pixel offset inside the focused staff before relayout
	 * @param newStaffY new staff Y position after relayout
	 * @return newStaffY + yInStaff
	 */
	static int restoreViewY(final int yInStaff, final int newStaffY) {
		return newStaffY + yInStaff;
	}

	/**
	 * Compare two starts to pick the anchor for auto-scroll.
	 * Longer duration wins; equal duration → smaller X (leftmost).
	 * 
	 * @param durA  duration of start A
	 * @param xA    X of start A
	 * @param durB  duration of start B
	 * @param xB    X of start B
	 * @return negative if A wins, positive if B wins, 0 if equal
	 */
	static int compareStarts(final long durA, final double xA, final long durB, final double xB) {
		if (durA != durB) {
			return Long.compare(durB, durA); // longer wins
		}
		return Double.compare(xA, xB); // smaller X wins
	}

	/**
	 * Holder for a playing element that starts at the current flush.
	 * Captures X (component space) and duration for auto-scroll decision.
	 */
	static final class PlayStart {
		final double x;
		final long duration;

		PlayStart(final double x, final long duration) {
			this.x = x;
			this.duration = duration;
		}
	}

	/**
	 * Find the longest starting element from a list.
	 * 
	 * @param started  list of starts (may be empty, may be null)
	 * @return longest start or null if empty
	 */
	static PlayStart longest(final List<PlayStart> started) {
		if (started == null || started.isEmpty()) {
			return null;
		}
		PlayStart result = started.get(0);
		for (int i = 1; i < started.size(); i++) {
			final PlayStart s = started.get(i);
			if (compareStarts(result.duration, result.x, s.duration, s.x) > 0) {
				result = s;
			}
		}
		return result;
	}

	/**
	 * Determine if a jump should occur based on the longest starter.
	 * 
	 * @param s        the longest starter (may be null)
	 * @param visible  current viewport visible rect (may be null)
	 * @return true if s != null and in jump zone
	 */
	static boolean shouldJump(final PlayStart s, final Rectangle visible) {
		return s != null && inJumpZone(s.x, visible);
	}

}
