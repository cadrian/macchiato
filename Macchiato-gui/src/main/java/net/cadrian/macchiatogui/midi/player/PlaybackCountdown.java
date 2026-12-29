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

import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Tempo;

/**
 * Resolves the score's first tempo and turns a configured countdown tick count
 * into a monotonic deadline plan.
 */
public final class PlaybackCountdown {

	public record CountdownPlan(int tickCount, double nanosPerTick, long totalNanos) {

		public static final CountdownPlan NONE = new CountdownPlan(0, 0, 0);

		public boolean isEmpty() {
			return tickCount <= 0;
		}
	}

	private PlaybackCountdown() {
	}

	public static CountdownPlan plan(final Score score, final int tickCount) {
		if (score == null || tickCount <= 0) {
			return CountdownPlan.NONE;
		}
		Tempo tempo = firstTempo(score);
		if (tempo == null) {
			tempo = new Tempo();
		}
		final TempoTiming timing = TempoTiming.of(tempo);
		final double nanosPerTick = timing.nanosPerBeat();
		final double total = nanosPerTick * tickCount;
		final long totalNanos = total >= Long.MAX_VALUE ? Long.MAX_VALUE : Math.round(total);
		return new CountdownPlan(tickCount, nanosPerTick, totalNanos);
	}

	private static Tempo firstTempo(final Score score) {
		Tempo result = null;
		long resultTick = Long.MAX_VALUE;
		final int staffCount = score.getStaffCount();
		for (int staffIndex = 0; staffIndex < staffCount; staffIndex++) {
			final Staff staff = score.getStaff(staffIndex);
			for (final StaffPlaybackTimeline.Entry entry : StaffPlaybackTimeline.of(staff).entries()) {
				if (entry.modelElement() instanceof final Tempo tempo) {
					final long startTick = entry.startTick();
					if (result == null || startTick < resultTick) {
						result = tempo;
						resultTick = startTick;
					}
					break;
				}
			}
		}
		return result;
	}

}
