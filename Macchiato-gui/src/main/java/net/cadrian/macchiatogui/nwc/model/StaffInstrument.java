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
	private boolean sendPatch;
	private int patch;
	private boolean sendBankSelect;
	private int bankMSB;
	private int bankLSB;
	private int transposition;
	private boolean pitchBendRangeEnabled;
	private int pitchBendRange;
	private final Map<Dynamics, Integer> dynVel = new EnumMap<>(Dynamics.class);

	public StaffInstrument() {
		// package only
		for (final Dynamics dyn : Dynamics.values()) {
			dynVel.put(dyn, dyn.defaultVelocity);
		}
	}

	public StaffInstrument copy() {
		final StaffInstrument result = new StaffInstrument();
		result.copyFrom(this);
		return result;
	}

	public void copyFrom(final StaffInstrument source) {
		name = source.name;
		sendPatch = source.sendPatch;
		patch = source.patch;
		sendBankSelect = source.sendBankSelect;
		bankMSB = source.bankMSB;
		bankLSB = source.bankLSB;
		transposition = source.transposition;
		pitchBendRangeEnabled = source.pitchBendRangeEnabled;
		pitchBendRange = source.pitchBendRange;
		for (final Dynamics dyn : Dynamics.values()) {
			dynVel.put(dyn, source.getDynVel(dyn));
		}
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public boolean isSendPatch() {
		return sendPatch;
	}

	public void setSendPatch(final boolean sendPatch) {
		this.sendPatch = sendPatch;
	}

	public int getPatch() {
		return patch;
	}

	public void setPatch(final int patch) {
		this.patch = patch;
	}

	public boolean isSendBankSelect() {
		return sendBankSelect;
	}

	public void setSendBankSelect(final boolean sendBankSelect) {
		this.sendBankSelect = sendBankSelect;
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

	public boolean isPitchBendRangeEnabled() {
		return pitchBendRangeEnabled;
	}

	public void setPitchBendRangeEnabled(final boolean pitchBendRangeEnabled) {
		this.pitchBendRangeEnabled = pitchBendRangeEnabled;
	}

	public int getPitchBendRange() {
		return pitchBendRange;
	}

	public void setPitchBendRange(final int pitchBendRange) {
		this.pitchBendRange = pitchBendRange;
	}

	public int getDynVel(final Dynamics dyn) {
		return dynVel.get(dyn);
	}

	public void setDynVel(final Dynamics dyn, final int vel) {
		dynVel.put(dyn, vel);
	}

}
