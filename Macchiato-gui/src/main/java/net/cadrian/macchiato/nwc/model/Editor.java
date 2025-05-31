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

public class Editor {

	private int activeStaff;
	private int caretIndex;
	private int caretPos;

	Editor() {
		// package only
	}

	public int getActiveStaff() {
		return activeStaff;
	}

	public void setActiveStaff(final int activeStaff) {
		this.activeStaff = activeStaff;
	}

	public int getCaretIndex() {
		return caretIndex;
	}

	public void setCaretIndex(final int caretIndex) {
		this.caretIndex = caretIndex;
	}

	public int getCaretPos() {
		return caretPos;
	}

	public void setCaretPos(final int cartPos) {
		this.caretPos = cartPos;
	}

}
