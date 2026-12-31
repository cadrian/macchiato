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

/**
 * Stand-alone mid-staff instrument change.
 */
public class InstrumentChange extends VisibleElement {

	private final StaffInstrument instrument = new StaffInstrument();

	public InstrumentChange() {
		setVisibility(Visibility.NEVER);
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitInstrumentChange(this);
	}

	public StaffInstrument getInstrument() {
		return instrument;
	}

	@Override
	public String toString() {
		return "InstrumentChange [instrument=" + instrument.getName() + ", " + super.toString() + "]";
	}

}
