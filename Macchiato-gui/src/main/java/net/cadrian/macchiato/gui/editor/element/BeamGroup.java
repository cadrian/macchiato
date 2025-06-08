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
package net.cadrian.macchiato.gui.editor.element;

import java.util.ArrayList;
import java.util.List;

public class BeamGroup {

	private final List<PositionedMusicalElement> group = new ArrayList<>();

	BeamGroup() {
		// package only
	}

	public int getGroupCount() {
		return group.size();
	}

	public PositionedMusicalElement getNote(final int index) {
		return group.get(index);
	}

	void addNote(final PositionedMusicalElement note) {
		group.add(note);
	}

}
