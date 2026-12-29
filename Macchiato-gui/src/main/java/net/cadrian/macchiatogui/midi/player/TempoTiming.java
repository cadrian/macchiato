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

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Tempo;

/**
 * Shared conversion from a model tempo (BPM over a possibly dotted or tuplet
 * base duration) to quarter-note BPM, MIDI MPQN and real beat duration.
 */
record TempoTiming(double quarterBpm, long microsPerQuarter, double nanosPerBeat) {

	static TempoTiming of(final Tempo tempo) {
		return of(tempo.getTempo(), tempo.getBase());
	}

	static TempoTiming of(final int bpm, final Duration base) {
		final long beatTicks = PlaybackTiming.computeDuration(base);
		final double quarterBpm = bpm * (double) beatTicks / NoteDuration.Tick.QUARTER;
		final long microsPerQuarter = Math.round(60_000_000.0 / quarterBpm);
		final double nanosPerBeat = 60_000_000_000.0 / bpm;
		return new TempoTiming(quarterBpm, microsPerQuarter, nanosPerBeat);
	}

}
