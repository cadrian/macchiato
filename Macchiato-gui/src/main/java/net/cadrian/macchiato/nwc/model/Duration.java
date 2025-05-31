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
package net.cadrian.macchiato.nwc.model;

public class Duration {

	private NoteDuration duration = NoteDuration.WHOLE;
	private boolean dotted;
	private int nuppletDivisor = 1;
	private NuppletPosition nuppletPosition;

	public Duration() {

	}

	public NoteDuration getDuration() {
		return duration;
	}

	public void setDuration(final NoteDuration duration) {
		this.duration = duration;
	}

	public boolean isDotted() {
		return dotted;
	}

	public void setDotted(final boolean dotted) {
		this.dotted = dotted;
	}

	public int getNuppletDivisor() {
		return nuppletDivisor;
	}

	public void setNuppletDivisor(final int nuppletDivisor) {
		this.nuppletDivisor = nuppletDivisor;
	}

	public NuppletPosition getNuppletPosition() {
		return nuppletPosition;
	}

	public void setNuppletPosition(final NuppletPosition nuppletPosition) {
		this.nuppletPosition = nuppletPosition;
	}

}
