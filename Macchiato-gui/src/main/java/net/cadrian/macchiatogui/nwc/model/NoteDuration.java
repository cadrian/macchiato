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

	WHOLE(Tick.WHOLE, 1, "Whole"), HALF(Tick.HALF, 2, "Half"), QUARTER(Tick.QUARTER, 4, "4th"),
	EIGHTH(Tick.EIGHTH, 8, "8th"), SIXTEENTH(Tick.SIXTEENTH, 16, "16th"), THIRTY_SECOND(Tick.THIRTY_SECOND, 32, "32nd"),
	SIXTY_FOURTH(Tick.SIXTY_FOURTH, 64, "64th");

	public interface Tick {
		// give the values enough divisors to be useful in even rare n-uplets
		long SIXTY_FOURTH = 3 * 3 * 5 * 7;
		long THIRTY_SECOND = SIXTY_FOURTH * 2;
		long SIXTEENTH = THIRTY_SECOND * 2;
		long EIGHTH = SIXTEENTH * 2;
		long QUARTER = EIGHTH * 2;
		long HALF = QUARTER * 2;
		long WHOLE = HALF * 2;
	}

	public final long tick;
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

	/** One step longer (clamped at WHOLE). */
	public NoteDuration longer() {
		return ordinal() == 0 ? this : values()[ordinal() - 1];
	}

	/** One step shorter (clamped at SIXTY_FOURTH). */
	public NoteDuration shorter() {
		return ordinal() == values().length - 1 ? this : values()[ordinal() + 1];
	}

	NoteDuration(final long tick, final int duration, final String name) {
		this.tick = tick;
		this.duration = duration;
		this.name = name;
	}

}
