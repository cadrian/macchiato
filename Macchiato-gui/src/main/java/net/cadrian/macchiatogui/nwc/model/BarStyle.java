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

public enum BarStyle {

	SINGLE("Single"), DOUBLE("Double"), BROKEN_SINGLE("BrokenSingle"), BROKEN_DOUBLE("BrokenDouble"),
	SECTION_OPEN("SectionOpen"), SECTION_CLOSE("SectionClose"), LOCAL_REPEAT_OPEN("LocalRepeatOpen"),
	LOCAL_REPEAT_CLOSE("LocalRepeatClose"), MASTER_REPEAT_OPEN("MasterRepeatOpen"),
	MASTER_REPEAT_CLOSE("MasterRepeatClose"), TRANSPARENT("Transparent");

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
