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

import java.util.EnumMap;
import java.util.Map;

public class StaffInstrument {

	private String name;
	private int patch;
	private int bankMSB;
	private int bankLSB;
	private int transposition;
	private final Map<Dynamics, Integer> dynVel = new EnumMap<>(Dynamics.class);

	StaffInstrument() {
		// package only
		for (final Dynamics dyn : Dynamics.values()) {
			dynVel.put(dyn, dyn.defaultVelocity);
		}
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public int getPatch() {
		return patch;
	}

	public void setPatch(final int patch) {
		this.patch = patch;
	}

	public int getBankMSB() {
		return bankMSB;
	}

	public void setBankMSB(final int bankMSB) {
		this.bankMSB = bankMSB;
	}

	public int getBankLSB() {
		return bankLSB;
	}

	public void setBankLSB(final int bankLSB) {
		this.bankLSB = bankLSB;
	}

	public int getTransposition() {
		return transposition;
	}

	public void setTransposition(final int transposition) {
		this.transposition = transposition;
	}

	public int getDynVel(final Dynamics dyn) {
		return dynVel.get(dyn);
	}

	public void setDynVel(final Dynamics dyn, final int vel) {
		dynVel.put(dyn, vel);
	}

}
