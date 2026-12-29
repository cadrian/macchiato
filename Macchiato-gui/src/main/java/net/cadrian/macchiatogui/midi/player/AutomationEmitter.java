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

import java.util.Set;
import java.util.TreeSet;

final class AutomationEmitter {

	interface Sink {
		void controlChange(long tick, int controller, int value);

		void tempoChange(long tick, int bpm);

		void pitchBend(long tick, int value);
	}

	private AutomationEmitter() {
	}

	static void emit(final AutomationTimeline timeline, final Iterable<Long> sampleTicks, final Sink sink) {
		for (final AutomationTarget target : timeline.getTargets()) {
			if (target.getKind() == AutomationTarget.Kind.NOTE_VELOCITY) {
				continue;
			}
			for (final AutomationCurve curve : timeline.getCurves(target)) {
				final Set<Long> ticks = new TreeSet<>();
				ticks.add(curve.getStartTick());
				ticks.add(curve.getEndTick());
				for (final Long tick : sampleTicks) {
					if (tick >= curve.getStartTick() && tick <= curve.getEndTick()) {
						ticks.add(tick);
					}
				}
				for (final Long tick : ticks) {
					if (!curve.emitsAt(tick)) {
						continue;
					}
					final double value = curve.valueAt(tick);
					if (target.getKind() == AutomationTarget.Kind.CONTROL_CHANGE) {
						sink.controlChange(tick, target.getController(), clampMidi(value));
					} else if (target.getKind() == AutomationTarget.Kind.TEMPO) {
						sink.tempoChange(tick, Math.max(1, (int) Math.round(value)));
					} else if (target.getKind() == AutomationTarget.Kind.PITCH_BEND) {
						sink.pitchBend(tick, clampPitchBend(value));
					}
				}
			}
		}
	}

	private static int clampMidi(final double value) {
		return Math.max(0, Math.min(127, (int) Math.round(value)));
	}

	private static int clampPitchBend(final double value) {
		return Math.max(0, Math.min(16383, (int) Math.round(value)));
	}

}
