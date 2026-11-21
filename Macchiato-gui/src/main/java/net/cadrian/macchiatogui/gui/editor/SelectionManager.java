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

/**
 * Selection state for a single staff: a contiguous range of element indices.
 *
 * <p>Selection membership is derived from the index range — elements carry no
 * per-element {@code selected} flag, so changing the selection is O(1)
 * regardless of staff size. The {@code applied*} range records what is
 * currently painted, so callers can compute a dirty rectangle for repaints.
 */
final class SelectionManager {

	private int anchor = -1;
	private int end = -1;
	private int appliedFrom = -1;
	private int appliedTo = -1;

	boolean hasSelection() {
		return anchor >= 0;
	}

	int getAnchor() {
		return anchor;
	}

	int getEnd() {
		return end;
	}

	int getAppliedFrom() {
		return appliedFrom;
	}

	int getAppliedTo() {
		return appliedTo;
	}

	void setAnchor(final int index) {
		anchor = index;
	}

	void setEnd(final int index) {
		end = index;
	}

	/**
	 * Set the logical range directly (used when recreating a selection on another
	 * staff, where there is no intermediate keystroke).
	 */
	void setRange(final int anchor, final int end) {
		this.anchor = anchor;
		this.end = end;
	}

	/**
	 * Record the range that is currently painted (after clamping).
	 */
	void markApplied(final int from, final int to) {
		appliedFrom = from;
		appliedTo = to;
	}

	void clear() {
		anchor = -1;
		end = -1;
		appliedFrom = -1;
		appliedTo = -1;
	}

	boolean isSelected(final int index) {
		return appliedFrom >= 0 && index >= appliedFrom && index <= appliedTo;
	}
}