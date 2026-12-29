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
import java.util.Locale;
import java.util.Map;

public enum MpcStyle {

	ABSOLUTE("Absolute"), LINEAR_SWEEP("Linear Sweep");

	private final String label;
	private static final Map<String, MpcStyle> MAP = new HashMap<>();
	static {
		for (final MpcStyle value : values()) {
			MAP.put(normalize(value.label), value);
			MAP.put(normalize(value.name()), value);
		}
	}

	private static String normalize(final String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ENGLISH);
	}

	MpcStyle(final String label) {
		this.label = label;
	}

	public static MpcStyle of(final String value) {
		return MAP.get(normalize(value));
	}

	public String getLabel() {
		return label;
	}

	@Override
	public String toString() {
		return label;
	}

}
