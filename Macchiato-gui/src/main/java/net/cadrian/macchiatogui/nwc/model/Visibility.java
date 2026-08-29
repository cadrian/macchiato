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

public enum Visibility {

	DEFAULT("Default"), ALWAYS("Always"), TOP_STAFF("Top Staff Only"), SINGLE_STAFF_PRINTS("Single Staff Prints"),
	MULTI_STAFF_PRINTS("Multi Staff Prints"), NEVER("Never");

	final String value;

	private static final Map<String, Visibility> MAP = new HashMap<>();
	static {
		for (final Visibility value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static Visibility of(final String value) {
		return MAP.get(value);
	}

	Visibility(final String value) {
		this.value = value;
	}

}
