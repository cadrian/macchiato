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
import java.util.List;
import java.util.Objects;

public class MusicalElementsGroup {

	private final List<PositionedMusicalElement> group = new ArrayList<>();
	private final String tag;
	private String glyphs;

	MusicalElementsGroup(final String tag) {
		this.tag = tag;
	}

	void setGlyphs(final String glyphs) {
		this.glyphs = glyphs;
	}

	public String getGlyphs() {
		return glyphs;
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

	public boolean sameRange(final MusicalElementsGroup other) {
		if (other == null) {
			return false;
		}
		if (group == null) {
			return other.group == null;
		}
		if (group.isEmpty()) {
			return other.group != null && other.group.isEmpty();
		}
		if (other.group == null || other.group.isEmpty()) {
			return false;
		}
		final PositionedMusicalElement f1 = group.get(0);
		final PositionedMusicalElement f2 = other.group.get(0);
		final PositionedMusicalElement e1 = group.get(group.size() - 1);
		final PositionedMusicalElement e2 = other.group.get(other.group.size() - 1);
		return Objects.equals(f1, f2) && Objects.equals(e1, e2);
	}

	@Override
	public int hashCode() {
		return Objects.hash(group, tag);
	}

	@Override
	public boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null || getClass() != obj.getClass()) {
			return false;
		}
		final MusicalElementsGroup other = (MusicalElementsGroup) obj;
		return Objects.equals(group, other.group) && Objects.equals(tag, other.tag);
	}

}
