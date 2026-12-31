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

public enum FlowStyle {

	CODA("Coda"), SEGNO("Segno"), FINE("Fine"), TO_CODA("ToCoda"), DA_CAPO("DaCapo"),
	DC_AL_CODA("DCalCoda"), DC_AL_FINE("DCalFine"), DAL_SEGNO("DalSegno"), DS_AL_CODA("DSalCoda"),
	DS_AL_FINE("DSalFine");

	final String value;

	private static final Map<String, FlowStyle> MAP = new HashMap<>();
	static {
		for (final FlowStyle style : values()) {
			MAP.put(style.value, style);
		}
	}

	public static FlowStyle of(final String value) {
		return MAP.get(value);
	}

	FlowStyle(final String value) {
		this.value = value;
	}

}
