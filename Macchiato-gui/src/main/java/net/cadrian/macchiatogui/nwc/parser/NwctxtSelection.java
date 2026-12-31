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
package net.cadrian.macchiatogui.nwc.parser;

/**
 * Selection metadata for a line-level nwctxt document (0-based staff index and
 * 0-based inclusive item range; negative values mean no selection).
 */
public final class NwctxtSelection {

	private int activeStaff;
	private int start = -1;
	private int end = -1;

	public NwctxtSelection() {
	}

	public NwctxtSelection(final int activeStaff, final int start, final int end) {
		this.activeStaff = activeStaff;
		this.start = start;
		this.end = end;
	}

	public int getActiveStaff() {
		return activeStaff;
	}

	public void setActiveStaff(final int activeStaff) {
		this.activeStaff = activeStaff;
	}

	public int getStart() {
		return start;
	}

	public void setStart(final int start) {
		this.start = start;
	}

	public int getEnd() {
		return end;
	}

	public void setEnd(final int end) {
		this.end = end;
	}

	public boolean isEmpty() {
		return start < 0 || end < 0 || end < start;
	}

	@Override
	public String toString() {
		return "NwctxtSelection [activeStaff=" + activeStaff + ", start=" + start + ", end=" + end + "]";
	}

}
