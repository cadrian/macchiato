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

public enum Dynamics {

	PIANISSISSIMO("ppp", 10), PIANISSIMO("pp", 30), PIANO("p", 45), MEZZO_PIANO("mp", 60), MEZZO_FORTE("mf", 75),
	FORTE("f", 92), FORTISSIMO("ff", 108), FORTISSIMIMO("fff", 127);

	final String value;
	final int defaultVelocity;

	private static final Map<String, Dynamics> MAP = new HashMap<>();
	static {
		for (final Dynamics value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static Dynamics of(final String value) {
		return MAP.get(value);
	}

	Dynamics(final String value, final int defaultVelocity) {
		this.value = value;
		this.defaultVelocity = defaultVelocity;
	}

	public String getLabel() {
		return value;
	}

}
