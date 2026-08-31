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

import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;

/**
 * Pure geometry and set-diff helpers for play-highlight dirty-rect computation.
 * No Swing, no font, no Graphics2D — unit-testable with primitives.
 */
final class PlayHighlight {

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

}
