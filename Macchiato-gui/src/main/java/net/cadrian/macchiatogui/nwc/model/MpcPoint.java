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

public class MpcPoint {

	private Integer timeOffset;
	private int value;

	public MpcPoint() {
	}

	public MpcPoint(final Integer timeOffset, final int value) {
		this.timeOffset = timeOffset;
		this.value = value;
	}

	public Integer getTimeOffset() {
		return timeOffset;
	}

	public void setTimeOffset(final Integer timeOffset) {
		this.timeOffset = timeOffset;
	}

	public boolean isReset() {
		return timeOffset == null;
	}

	public int getValue() {
		return value;
	}

	public void setValue(final int value) {
		this.value = Math.max(0, Math.min(127, value));
	}

	@Override
	public String toString() {
		return "MpcPoint [timeOffset=" + timeOffset + ", value=" + value + "]";
	}

}
