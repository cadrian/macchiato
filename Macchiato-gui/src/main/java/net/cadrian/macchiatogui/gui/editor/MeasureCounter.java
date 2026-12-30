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
 * Shared measure-number allocation for the editor bars header and print
 * layout. Excluded bars are not numbered and do not consume a number.
 */
public final class MeasureCounter {

	public static final int NUMBER_NONE = -1;

	private int nextNumber;

	public MeasureCounter(final int startingBar) {
		nextNumber = Math.max(0, startingBar);
	}

	public int getNextNumber() {
		return nextNumber;
	}

	public int allocate(final boolean excludeFromBarCount) {
		if (excludeFromBarCount) {
			return NUMBER_NONE;
		}
		return nextNumber++;
	}

}
