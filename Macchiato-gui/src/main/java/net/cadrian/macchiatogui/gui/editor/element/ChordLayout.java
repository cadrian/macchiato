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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.cadrian.macchiatogui.nwc.model.NoteDuration;

/**
 * Deterministic, one-shot layout of noteheads on one stem side of a chord (or
 * single note). Computes each notehead's absolute X offset
 * ({@link NoteHeadItem#getPositionX()}) and each accidental's absolute X offset
 * ({@link NoteHeadItem#getAccidentalOffset()}), plus the stem-X for the side.
 * Replaces the former per-item iterative accidental constraint.
 *
 * <p>
 * Reference: standard engraving (Gould). Stemless heads follow stemmed voicing;
 * seconds offset as if stemmed. After voicing, WHOLE noteheads are shifted so
 * their oval shares an optical center with the black-head column (SMuFL glyphs
 * are left-edge registered; the whole is wider). This is not bar-centering.
 * Priority: usable over pixel-perfect.
 */
public final class ChordLayout {

	/** Position-step threshold: |ΔPos| == this means a second (voicing applies). */
	private static final int VOICING_SECOND_THRESHOLD = 1;

	/**
	 * Position-step threshold at or below which two accidentals collide (a third or
	 * less).
	 */
	private static final int ACCIDENTAL_COLLIDE_THRESHOLD = 2;

	private final double stemX;
	private final double sideAccSpace;

	/**
	 * Lay out one stem side. Sets {@code position} and {@code accidentalOffset} on
	 * every item as a side effect.
	 *
	 * @param items         noteheads on this side (unsorted; will be sorted by
	 *                      pitch)
	 * @param noteheadWidth black-head column width ({@code noteheadHalfFilled}) at
	 *                      this zoom; voicing and stem X use this, not the first
	 *                      head's glyph
	 * @param zoom          current zoom
	 * @param up            true if this is the stem-up side, false for stem-down
	 * @return the stem-X for this side (rightmost right edge if up, leftmost left
	 *         edge if down)
	 */
	public ChordLayout(final List<NoteHeadItem> items, final double noteheadWidth, final double zoom,
			final boolean up) {
		this(items, noteheadWidth, zoom, up, 0);
	}

	public ChordLayout(final List<NoteHeadItem> items, final double noteheadWidth, final double zoom,
			final boolean up, final double extraAccidentalSpace) {
		if (items.isEmpty()) {
			stemX = sideAccSpace = 0;
			return;
		}

		// Sort ascending by pitch (getPositionY returns the staff position).
		final List<NoteHeadItem> sorted = new ArrayList<>(items);
		sorted.sort(Comparator.comparingDouble(NoteHeadItem::getPositionY));

		// Step 1: voicing offsets (seconds).
		final boolean[] alternate = { false };
		final double[] voicing = computeVoicing(sorted, noteheadWidth, up, alternate);
		// pre-set positions without accidentals, to manage accidental/notehead
		// collisions
		for (int i = sorted.size() - 1; i >= 0; i--) {
			final NoteHeadItem item = sorted.get(i);
			final double position = voicing[i];
			item.setPosition(position);
		}

		// Steps 2-3: accidental stacking.
		double maxAccidentalWidth = 0;
		for (final NoteHeadItem item : sorted) {
			if (item.hasAccidental()) {
				maxAccidentalWidth = Math.max(maxAccidentalWidth, item.getAccidentalWidth(zoom));
			}
		}
		final double colWidth = maxAccidentalWidth > 0 ? maxAccidentalWidth + zoom / 10 : 0;
		final double[] columns = computeAccidentalColumns(sorted, colWidth, zoom);
		double maxCol = 0;
		for (int i = 0; i < sorted.size(); i++) {
			if (sorted.get(i).hasAccidental()) {
				maxCol = Math.max(maxCol, columns[i]);
			}
		}
		final double sideAccSpace = maxAccidentalWidth > 0 ? maxCol : 0;

		// Step 4: assign positions and accidental offsets from the unshifted column.
		// Stem X uses that column (not the shifted oval). WHOLE heads then move so
		// their oval shares the black-head optical center.
		double stemX = -Double.MAX_VALUE;
		for (int i = sorted.size() - 1; i >= 0; i--) {
			final NoteHeadItem item = sorted.get(i);
			final double position = voicing[i] + sideAccSpace;
			item.setPosition(position);
			if (item.hasAccidental()) {
				final double thisAccW = item.getAccidentalWidth(zoom);
				final double rightEdge = position - zoom / 10 - extraAccidentalSpace - columns[i];
				item.setAccidentalOffset(rightEdge - thisAccW);
			} else {
				item.setAccidentalOffset(0);
			}
			if (up) {
				stemX = Math.max(stemX, position + noteheadWidth);
			} else {
				stemX = Math.max(stemX, position);
			}
			if (item.getItemDuration().getDuration() == NoteDuration.WHOLE) {
				item.setPosition(position + (noteheadWidth - item.getNoteheadWidth(zoom)) / 2);
			}
		}
		this.stemX = alternate[0] && up ? stemX - noteheadWidth : stemX;
		this.sideAccSpace = sideAccSpace;
	}

	/**
	 * Alternating offset for runs of seconds. Stem-up: lowest at 0, then
	 * NOTEHEAD_W, 0, ... Stem-down: lowest at NOTEHEAD_W, then 0, NOTEHEAD_W, ...
	 */
	private static double[] computeVoicing(final List<NoteHeadItem> sorted, final double noteheadWidth,
			final boolean up, final boolean[] alternate) {
		final double[] voicing = new double[sorted.size()];
		int runStart = -1;
		alternate[0] = false;
		for (int i = 0; i < sorted.size(); i++) {
			final boolean continuesRun = i > 0 && Math
					.abs(sorted.get(i).getPositionY() - sorted.get(i - 1).getPositionY()) <= VOICING_SECOND_THRESHOLD;
			if (continuesRun) {
				if (runStart == -1) {
					runStart = i - 1;
				}
			} else {
				if (runStart != -1) {
					assignRun(voicing, runStart, i - 1, noteheadWidth, up);
					alternate[0] = true;
					runStart = -1;
				}
			}
		}
		if (runStart != -1) {
			assignRun(voicing, runStart, sorted.size() - 1, noteheadWidth, up);
			alternate[0] = true;
		}
		return voicing;
	}

	private static void assignRun(final double[] voicing, final int start, final int end, final double noteheadWidth,
			final boolean up) {
		for (int i = start; i <= end; i++) {
			final int indexInRun = i - start;
			final boolean oppositeStem = indexInRun % 2 == 0; // lowest is opposite stem
			if (up) {
				voicing[i] = oppositeStem ? 0 : noteheadWidth;
			} else {
				voicing[i] = oppositeStem ? -noteheadWidth : 0;
			}
		}
	}

	/**
	 * Column index per item (0 = rightmost accidental column). Colliding
	 * accidentals (≤ ACCIDENTAL_COLLIDE_THRESHOLD steps apart) step left.
	 *
	 * @param zoom
	 */
	private static double[] computeAccidentalColumns(final List<NoteHeadItem> sorted, final double colWidth,
			final double zoom) {

		final double[] columns = new double[sorted.size()];
		for (int i = 1; i < sorted.size(); i++) {
			final double pitch = sorted.get(i).getPositionY();
			if (sorted.get(i).hasAccidental()) {
				final double pitch2 = sorted.get(i - 1).getPositionY();
				if (Math.abs(pitch2 - pitch) <= VOICING_SECOND_THRESHOLD) {
					columns[i] += sorted.get(i).getNotePositionX(zoom) - sorted.get(i - 1).getNotePositionX(zoom);
				}
			}
		}

		double prevPitch = Double.NaN;
		int col = 0;
		for (int i = sorted.size() - 1; i >= 0; i--) {
			if (sorted.get(i).hasAccidental()) {
				final double pitch = sorted.get(i).getPositionY();
				if (!Double.isNaN(prevPitch) && Math.abs(pitch - prevPitch) <= ACCIDENTAL_COLLIDE_THRESHOLD) {
					col++;
				} else {
					col = 0;
				}
				columns[i] += col * colWidth;
				prevPitch = pitch;
			}
		}

		return columns;
	}

	public double getStemX() {
		return stemX;
	}

	public double getSideAccSpace() {
		return sideAccSpace;
	}
}
