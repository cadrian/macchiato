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

public class Duration {

	private NoteDuration duration = NoteDuration.WHOLE;
	private int dotted;
	private int tupletDivisor = 1;
	private int tupletTime;
	private TupletPosition tupletPosition;

	public Duration() {

	}

	public NoteDuration getDuration() {
		return duration;
	}

	public void setDuration(final NoteDuration duration) {
		this.duration = duration;
	}

	public int getDotted() {
		return dotted;
	}

	public void setDotted(final int dotted) {
		this.dotted = dotted;
	}

	public int getTupletDivisor() {
		return tupletDivisor;
	}

	public void setTupletDivisor(final int nuppletDivisor) {
		tupletDivisor = Math.max(1, nuppletDivisor);
		tupletTime = 0;
	}

	/**
	 * Number of normal notes replaced by the tuplet (e.g. 2 for a 3-on-2
	 * triplet, 3 for a 2-on-3 duplet). When unset, falls back to the legacy
	 * divisor-only calculation for NWC files.
	 */
	public int getTupletTime() {
		return tupletTime > 0 ? tupletTime : legacyTupletTime(tupletDivisor);
	}

	public void setTupletTime(final int tupletTime) {
		this.tupletTime = Math.max(1, tupletTime);
	}

	public static int legacyTupletTime(final int divisor) {
		if (divisor <= 1) {
			return 1;
		}
		return (int) Long.highestOneBit(divisor - 1);
	}

	public TupletPosition getTupletPosition() {
		return tupletPosition;
	}

	public void setTupletPosition(final TupletPosition nuppletPosition) {
		tupletPosition = nuppletPosition;
	}

}
