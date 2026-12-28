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

public enum DynamicStyle {

	fff(127, "Fortississimo"), ff(108, "Fortissimo"), f(92, "Forte"), mf(75, "Mezzo Forte"),
	mp(60, "Mezzo Piano"), p(45, "Piano"), pp(30, "Pianissimo"), ppp(10, "Pianississimo");

	public final int velocity;
	private final String label;

	private DynamicStyle(final int velocity, final String label) {
		this.velocity = velocity;
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	@Override
	public String toString() {
		return label;
	}

	private static final Map<String, DynamicStyle> MAP = new HashMap<>();

	static {
		for (final DynamicStyle style : values()) {
			MAP.put(style.name(), style);
		}
	}

	public static DynamicStyle of(final String style) {
		return MAP.get(style.toLowerCase());
	}

}
