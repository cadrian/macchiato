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
	private int tupletDivisor = 1;
	private TupletPosition tupletPosition;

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

	public int getTupletDivisor() {
		return tupletDivisor;
	}

	public void setTupletDivisor(final int nuppletDivisor) {
		this.tupletDivisor = nuppletDivisor;
	}

	public TupletPosition getTupletPosition() {
		return tupletPosition;
	}

	public void setTupletPosition(final TupletPosition nuppletPosition) {
		this.tupletPosition = nuppletPosition;
	}

}
