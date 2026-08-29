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

public class TimeSignature extends VisibleElement {

	private TimeSig sig = TimeSig.STANDARD;
	private int beats = 4;
	private NoteDuration beatValue = NoteDuration.QUARTER;

	public TimeSignature() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitTimeSignature(this);
	}

	public TimeSig getSig() {
		return sig;
	}

	public void setSig(final TimeSig sig) {
		this.sig = sig;
	}

	public int getBeats() {
		return beats;
	}

	public void setBeats(final int beats) {
		this.beats = beats;
	}

	public NoteDuration getBeatValue() {
		return beatValue;
	}

	public void setBeatValue(final NoteDuration beatValue) {
		this.beatValue = beatValue;
	}

	@Override
	public String toString() {
		return "TimeSignature [sig=" + sig + ", beats=" + beats + ", beatValue=" + beatValue + "]";
	}

}
