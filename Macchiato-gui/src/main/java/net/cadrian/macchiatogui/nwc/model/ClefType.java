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

import java.util.HashMap;
import java.util.Map;

public enum ClefType {

	TREBLE(34, "Treble"), BASS(22, "Bass"), ALTO(28, "Alto"), TENOR(26, "Tenor"), PERCUSSION(34, "Percussion");

	final int positionZero;
	final String value;

	private static final Map<String, ClefType> MAP = new HashMap<>();
	static {
		for (final ClefType value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static ClefType of(final String value) {
		return MAP.get(value);
	}

	ClefType(final int positionZero, final String value) {
		this.positionZero = positionZero;
		this.value = value;
	}

	public String getValue() {
		return value;
	}

	public int getPositionZero() {
		return positionZero;
	}

}
