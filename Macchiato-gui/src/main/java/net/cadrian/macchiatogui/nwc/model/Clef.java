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

public class Clef extends VisibleElement {

	private ClefType type = ClefType.TREBLE;
	private ClefOctaveShift octaveShift = ClefOctaveShift.NONE;

	public Clef() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitClef(this);
	}

	public ClefType getType() {
		return type;
	}

	public void setType(final ClefType type) {
		this.type = type;
	}

	public ClefOctaveShift getOctaveShift() {
		return octaveShift;
	}

	public void setOctaveShift(final ClefOctaveShift octaveShift) {
		this.octaveShift = octaveShift;
	}

	@Override
	public String toString() {
		return "Clef [type=" + type + ", octaveShift=" + octaveShift + "]";
	}

}
