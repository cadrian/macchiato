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
package net.cadrian.macchiatogui.nwc.instrument;

import java.util.List;

import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;

/**
 * Immutable definition of a predefined instrument parsed from an
 * {@code .nwcitree} file.
 */
public record InstrumentDefinition(String name, String branch, int patch, boolean hasBank, int bankMSB, int bankLSB,
		int transposition, List<Integer> dynVel) {

	public InstrumentDefinition {
		dynVel = List.copyOf(dynVel);
	}

	public void applyTo(final StaffInstrument instrument) {
		instrument.setName(name);
		instrument.setSendPatch(true);
		instrument.setPatch(patch);
		instrument.setSendBankSelect(hasBank);
		if (hasBank) {
			instrument.setBankMSB(bankMSB);
			instrument.setBankLSB(bankLSB);
		}
		instrument.setTransposition(transposition);
		final Dynamics[] dynamics = Dynamics.values();
		for (int i = 0; i < dynamics.length; i++) {
			instrument.setDynVel(dynamics[i], dynVel.get(i));
		}
	}

	@Override
	public String toString() {
		return name;
	}

}
