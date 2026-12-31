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
package net.cadrian.macchiatogui.midi.player;

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.DurationTiming;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

final class PlaybackTiming {

	private PlaybackTiming() {
	}

	static long computeDuration(final Duration itemDuration) {
		return DurationTiming.ticks(itemDuration);
	}

	static long getDuration(final NoteDuration noteDuration, final long num, final long den) {
		final long duration = switch (noteDuration) {
		case WHOLE -> NoteDuration.Tick.WHOLE * num / den;
		case HALF -> NoteDuration.Tick.HALF * num / den;
		case QUARTER -> NoteDuration.Tick.QUARTER * num / den;
		case EIGHTH -> NoteDuration.Tick.EIGHTH * num / den;
		case SIXTEENTH -> NoteDuration.Tick.SIXTEENTH * num / den;
		case THIRTY_SECOND -> NoteDuration.Tick.THIRTY_SECOND * num / den;
		case SIXTY_FOURTH -> NoteDuration.Tick.SIXTY_FOURTH * num / den;
		default -> throw new IllegalStateException("unexpected duration");
		};
		return duration;
	}

	static long pauseDuration(final VisibleElement element) {
		if (element instanceof final TempoVariance variance && variance.getStyle().isPauseStyle()
				&& variance.getPause() > 0) {
			return getDuration(NoteDuration.SIXTEENTH, 1, 1) * variance.getPause();
		}
		return 0;
	}

	static long writtenDuration(final VisibleElement element) {
		if (element instanceof final SoundingElement sounding) {
			if (sounding.isGrace()) {
				return 0;
			}
			long duration = computeDuration(sounding.getDuration());
			if (sounding instanceof final Chord chord && chord.getDuration2() != null) {
				duration = Math.min(duration, computeDuration(chord.getDuration2()));
			}
			return duration;
		}
		if (element instanceof final Rest rest) {
			return computeDuration(rest.getDuration());
		}
		if (element instanceof final RestChord restChord) {
			final long primary = computeDuration(restChord.getChord().getDuration());
			final long secondary = restChord.getChord().getDuration2() == null ? primary
					: computeDuration(restChord.getChord().getDuration2());
			return Math.min(primary, secondary);
		}
		return 0;
	}

}
