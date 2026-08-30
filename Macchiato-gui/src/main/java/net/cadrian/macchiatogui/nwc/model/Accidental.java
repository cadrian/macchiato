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

public enum Accidental {

	NATURAL(0, "n"), SHARP(1, "#"), FLAT(-1, "b"), DOUBLE_SHARP(2, "x"), DOUBLE_FLAT(-2, "v");

	final int alteration;
	final String value;

	private static final Map<String, Accidental> MAP = new HashMap<>();
	static {
		for (final Accidental value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static Accidental of(final String value) {
		return MAP.get(value);
	}

	Accidental(final int alteration, final String value) {
		this.alteration = alteration;
		this.value = value;
	}

	public int getAlteration() {
		return alteration;
	}

}
