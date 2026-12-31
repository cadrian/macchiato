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
package net.cadrian.macchiatogui.nwc.model;

public class RestChord extends VisibleElement {

	private final Chord chord = new Chord();

	public RestChord() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitRestChord(this);
	}

	public Chord getChord() {
		return chord;
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final RestChord restChord) {
			chord.copy(restChord.chord);
		}
	}

	@Override
	public String toString() {
		return "RestChord [chord=" + chord + "]";
	}

}
