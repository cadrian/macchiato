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

import java.util.HashMap;
import java.util.Map;

public enum BarStyle {

	SINGLE("Single"), DOUBLE("Double"), BROKEN_SINGLE("Broken Single"), BROKEN_DOUBLE("Broken Double"),
	SECTION_OPEN("Section Open"), SECTION_CLOSE("Section Close"), LOCAL_REPEAT_OPEN("Local Repeat Open"),
	LOCAL_REPEAT_CLOSE("Local Repeat Close"), MASTER_REPEAT_OPEN("Master Repeat Open"),
	MASTER_REPEAT_CLOSE("Master Repeat Close"), TRANSPARENT("Transparent");

	final String value;

	private static final Map<String, BarStyle> MAP = new HashMap<>();
	static {
		for (final BarStyle value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static BarStyle of(final String value) {
		return MAP.get(value);
	}

	BarStyle(final String value) {
		this.value = value;
	}

}
