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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

final class TempoAutomationPlanner {

	record Plan(AutomationTimeline timeline, List<Long> sampleTicks) {
	}

	private record TempoMark(int index, long tick, double quarterBpm) {
	}

	private record VarianceMark(int index, long tick, TempoVariance variance) {
	}

	private TempoAutomationPlanner() {
	}

	static Plan plan(final Staff staff) {
		final List<TempoMark> tempos = new ArrayList<>();
		final List<VarianceMark> variances = new ArrayList<>();
		final Set<Long> sampleTicks = new TreeSet<>();
		final StaffPlaybackTimeline staffTimeline = StaffPlaybackTimeline.of(staff);
		for (final StaffPlaybackTimeline.Entry entry : staffTimeline.entries()) {
			final int index = entry.index();
			final VisibleElement element = entry.modelElement();
			final long start = entry.startTick();
			if (element instanceof final Tempo tempo) {
				tempos.add(new TempoMark(index, start, quarterBpm(tempo)));
				sampleTicks.add(start);
			} else if (element instanceof final TempoVariance variance) {
				variances.add(new VarianceMark(index, start, variance));
				sampleTicks.add(start);
			} else if (element instanceof Rest || element instanceof SoundingElement) {
				sampleTicks.add(start);
			}
		}

		final AutomationTimeline timeline = new AutomationTimeline();
		for (final VarianceMark variance : variances) {
			if (!variance.variance.getStyle().isMidiRamp()) {
				continue;
			}
			final TempoMark previous = previousTempo(tempos, variance.index);
			final TempoMark next = nextTempo(tempos, variance.index);
			if (previous == null || next == null) {
				continue;
			}
			final long start = variance.tick;
			final long end = next.tick;
			if (end <= start) {
				continue;
			}
			timeline.addCurve(AutomationTarget.TEMPO,
					LinearAutomationCurve.ramp(start, previous.quarterBpm, end, next.quarterBpm));
			sampleTicks.add(start);
			sampleTicks.add(end);
		}
		return new Plan(timeline, List.copyOf(sampleTicks));
	}

	private static TempoMark previousTempo(final List<TempoMark> tempos, final int index) {
		TempoMark result = null;
		for (final TempoMark tempo : tempos) {
			if (tempo.index < index) {
				result = tempo;
			} else {
				break;
			}
		}
		return result;
	}

	private static TempoMark nextTempo(final List<TempoMark> tempos, final int index) {
		for (final TempoMark tempo : tempos) {
			if (tempo.index > index) {
				return tempo;
			}
		}
		return null;
	}

	private static double quarterBpm(final Tempo tempo) {
		final Duration base = tempo.getBase();
		final double beatTicks = switch (base.getDotted()) {
		case 1 -> base.getDuration().tick * 1.5;
		case 2 -> base.getDuration().tick * 1.75;
		default -> base.getDuration().tick;
		};
		return tempo.getTempo() * beatTicks / NoteDuration.Tick.QUARTER;
	}

}
