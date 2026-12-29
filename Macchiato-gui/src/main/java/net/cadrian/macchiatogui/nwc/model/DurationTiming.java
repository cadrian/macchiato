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

/**
 * Shared duration-to-tick conversion for layout and playback. Dots compose with
 * the explicit tuplet time/notes ratio; non-tuplet and 3-on-2 triplet results
 * remain identical to the legacy calculation.
 */
public final class DurationTiming {

	private DurationTiming() {
	}

	public static long ticks(final Duration itemDuration) {
		final long baseTicks = switch (itemDuration.getDuration()) {
		case WHOLE -> NoteDuration.Tick.WHOLE;
		case HALF -> NoteDuration.Tick.HALF;
		case QUARTER -> NoteDuration.Tick.QUARTER;
		case EIGHTH -> NoteDuration.Tick.EIGHTH;
		case SIXTEENTH -> NoteDuration.Tick.SIXTEENTH;
		case THIRTY_SECOND -> NoteDuration.Tick.THIRTY_SECOND;
		case SIXTY_FOURTH -> NoteDuration.Tick.SIXTY_FOURTH;
		default -> throw new IllegalStateException("unexpected duration");
		};
		final long dottedNum;
		final long dottedDen;
		switch (itemDuration.getDotted()) {
		case 0 -> {
			dottedNum = 1;
			dottedDen = 1;
		}
		case 1 -> {
			dottedNum = 3;
			dottedDen = 2;
		}
		case 2 -> {
			dottedNum = 7;
			dottedDen = 4;
		}
		default -> throw new IllegalStateException("unexpected dotted value");
		}
		final int notes = itemDuration.getTupletDivisor();
		final int time = itemDuration.getTupletTime();
		if (notes <= 1 && time == 1) {
			return baseTicks * dottedNum / dottedDen;
		}
		return Math.round((double) baseTicks * dottedNum * time / ((double) dottedDen * notes));
	}

}
