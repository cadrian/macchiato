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

import java.util.Map;
import java.util.TreeMap;

public enum NoteDuration {

	WHOLE(1, "Whole"), HALF(2, "Half"), QUARTER(4, "4th"), EIGHTH(8, "8th"), SIXTEENTH(16, "16th"),
	THIRTY_SECOND(32, "32nd"), SIXTY_FOURTH(64, "64th");

	final int duration;
	final String name;

	private static final Map<Integer, NoteDuration> DURATION_MAP = new TreeMap<>();
	private static final Map<String, NoteDuration> NAME_MAP = new TreeMap<>();
	static {
		for (final NoteDuration value : values()) {
			DURATION_MAP.put(value.duration, value);
			NAME_MAP.put(value.name, value);
		}
	}

	public static NoteDuration of(final int duration) {
		return DURATION_MAP.get(duration);
	}

	public static NoteDuration of(final String name) {
		return NAME_MAP.get(name);
	}

	NoteDuration(final int duration, final String name) {
		this.duration = duration;
		this.name = name;
	}

}
