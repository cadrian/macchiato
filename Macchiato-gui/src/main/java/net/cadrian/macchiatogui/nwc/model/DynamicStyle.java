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

	fff(127), ff(108), f(92), mf(75), mp(60), p(45), pp(30), ppp(10);

	public final int velocity;

	private DynamicStyle(final int velocity) {
		this.velocity = velocity;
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
