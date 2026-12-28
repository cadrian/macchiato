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

public enum EndingBar {

	NONE("Open (hidden)", BarStyle.TRANSPARENT), SECTION_CLOSE("Section Close", BarStyle.SECTION_CLOSE),
	MASTER_REPEAST_CLOSE("Master Repeat Close", BarStyle.MASTER_REPEAT_CLOSE), SINGLE("Single", BarStyle.SINGLE),
	DOUBLE("Double", BarStyle.DOUBLE);

	final String value;
	public final BarStyle barStyle;

	private static final Map<String, EndingBar> MAP = new HashMap<>();
	static {
		for (final EndingBar value : values()) {
			MAP.put(value.value, value);
		}
	}

	public static EndingBar of(final String value) {
		return MAP.get(value);
	}

	EndingBar(final String value, final BarStyle barStyle) {
		this.value = value;
		this.barStyle = barStyle;
	}

	public String getLabel() {
		return value;
	}

}
