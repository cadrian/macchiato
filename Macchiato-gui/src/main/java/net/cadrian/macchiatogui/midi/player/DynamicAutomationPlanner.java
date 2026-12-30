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

import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

final class DynamicAutomationPlanner {

	private static final int BASE_VELOCITY = 64;
	private static final int MIDI_CHANNEL_VOLUME = 7;

	record Plan(AutomationTimeline timeline, List<Long> sampleTicks) {
	}

	private record Timed(int index, VisibleElement element, long start, long end) {
	}

	private record DynamicMark(int index, long tick, Dynamic dynamic) {
	}

	private record VarianceMark(int index, long tick, DynamicVariance variance) {
	}

	private record HairpinRun(int startIndex, int endIndex, long startTick, HairPin type) {
	}

	private record RampSpec(long start, long end, DynamicMark previous, DynamicMark next) {
	}

	private DynamicAutomationPlanner() {
	}

	static Plan plan(final Staff staff) {
		final List<Timed> timed = new ArrayList<>();
		final List<DynamicMark> dynamics = new ArrayList<>();
		final List<VarianceMark> variances = new ArrayList<>();
		final Set<Long> sampleTicks = new TreeSet<>();
		final StaffPlaybackTimeline staffTimeline = StaffPlaybackTimeline.of(staff);
		for (final StaffPlaybackTimeline.Entry entry : staffTimeline.entries()) {
			final int index = entry.index();
			final VisibleElement element = entry.modelElement();
			final long start = entry.startTick();
			timed.add(new Timed(index, element, start, entry.endTick()));
			if (element instanceof final Dynamic dynamic) {
				dynamics.add(new DynamicMark(index, start, dynamic));
				sampleTicks.add(start);
			} else if (element instanceof final DynamicVariance variance) {
				variances.add(new VarianceMark(index, start, variance));
				sampleTicks.add(start);
			} else if (element instanceof Rest) {
				sampleTicks.add(start);
			} else if (element instanceof SoundingElement) {
				sampleTicks.add(start);
			}
		}

		final List<HairpinRun> hairpinRuns = findHairpinRuns(timed);
		final AutomationTimeline timeline = new AutomationTimeline();

		for (final VarianceMark variance : variances) {
			if (!variance.variance.getStyle().isMidiRamp()) {
				continue;
			}
			final DynamicMark previous = previousDynamic(dynamics, variance.index);
			final DynamicMark next = nextDynamic(dynamics, variance.index);
			if (next == null) {
				continue;
			}
			addRamp(timeline, sampleTicks, new RampSpec(variance.tick, next.tick, previous, next));
		}

		for (final HairpinRun run : hairpinRuns) {
			final VarianceMark precedingVariance = latestVarianceBefore(variances, run.startIndex);
			final DynamicMark precedingDynamic = latestDynamicBefore(dynamics, run.startIndex);
			if (precedingVariance != null
					&& (precedingDynamic == null || precedingVariance.index > precedingDynamic.index)) {
				// The variance owns this ramp; the hairpin only borrows its position.
				continue;
			}
			final DynamicMark previous = previousDynamic(dynamics, run.startIndex);
			final DynamicMark next = nextDynamic(dynamics, run.endIndex);
			if (next == null) {
				continue;
			}
			addRamp(timeline, sampleTicks, new RampSpec(run.startTick, next.tick, previous, next));
		}

		// rfz/sfz are one-note accents, not ramps; add them last so they win
		// over any ramp that happens to cover the accented note.
		for (final VarianceMark variance : variances) {
			if (variance.variance.getStyle().isMidiRamp()) {
				continue;
			}
			final double factor = switch (variance.variance.getStyle()) {
			case RINFORZANDO -> 1.25;
			case SFORZANDO -> 1.5;
			default -> 0.0;
			};
			if (factor == 0.0) {
				continue;
			}
			final Timed nextSounding = nextSounding(timed, variance.index);
			if (nextSounding == null) {
				continue;
			}
			final DynamicMark base = latestDynamicBefore(dynamics, nextSounding.index);
			final double baseVelocity = base == null ? BASE_VELOCITY : base.dynamic.getVelocity();
			final double accented = Math.min(127.0, baseVelocity * factor);
			timeline.addCurve(AutomationTarget.NOTE_VELOCITY,
					LinearAutomationCurve.ramp(nextSounding.start, accented, nextSounding.start, accented));
			sampleTicks.add(nextSounding.start);
		}

		return new Plan(timeline, List.copyOf(sampleTicks));
	}

	private static void addRamp(final AutomationTimeline timeline, final Set<Long> sampleTicks,
			final RampSpec ramp) {
		final long start = ramp.start();
		final long end = ramp.end();
		final DynamicMark previous = ramp.previous();
		final DynamicMark next = ramp.next();
		if (end <= start) {
			return;
		}
		sampleTicks.add(start);
		sampleTicks.add(end);
		final double startVelocity = previous == null ? BASE_VELOCITY : previous.dynamic.getVelocity();
		final double endVelocity = next.dynamic.getVelocity();
		timeline.addCurve(AutomationTarget.NOTE_VELOCITY,
				LinearAutomationCurve.ramp(start, startVelocity, end, endVelocity));
		if (previous != null && previous.dynamic.isVolumeOverridden() && next.dynamic.isVolumeOverridden()) {
			final Integer startVolume = previous.dynamic.getVolumeOverride();
			final Integer endVolume = next.dynamic.getVolumeOverride();
			if (startVolume != null && endVolume != null) {
				timeline.addCurve(AutomationTarget.controlChange(MIDI_CHANNEL_VOLUME),
						LinearAutomationCurve.ramp(start, startVolume, end, endVolume));
			}
		}
	}

	private static List<HairpinRun> findHairpinRuns(final List<Timed> timed) {
		final List<HairpinRun> result = new ArrayList<>();
		int startIndex = -1;
		int endIndex = -1;
		long startTick = 0;
		HairPin type = null;
		for (final Timed item : timed) {
			final VisibleElement element = item.element;
			if (element instanceof Rest) {
				if (type != null) {
					result.add(new HairpinRun(startIndex, endIndex, startTick, type));
					type = null;
				}
				continue;
			}
			if (!(element instanceof final SoundingElement sounding)) {
				continue;
			}
			final HairPin hairPin = sounding.getHairPin();
			if (hairPin == null) {
				if (type != null) {
					result.add(new HairpinRun(startIndex, endIndex, startTick, type));
					type = null;
				}
			} else if (type == hairPin) {
				endIndex = item.index;
			} else {
				if (type != null) {
					result.add(new HairpinRun(startIndex, endIndex, startTick, type));
				}
				type = hairPin;
				startIndex = item.index;
				endIndex = item.index;
				startTick = item.start;
			}
		}
		if (type != null) {
			result.add(new HairpinRun(startIndex, endIndex, startTick, type));
		}
		return result;
	}

	private static Timed nextSounding(final List<Timed> timed, final int afterIndex) {
		for (final Timed item : timed) {
			if (item.index > afterIndex && item.element instanceof SoundingElement) {
				return item;
			}
		}
		return null;
	}

	private static DynamicMark previousDynamic(final List<DynamicMark> dynamics, final int index) {
		DynamicMark result = null;
		for (final DynamicMark dynamic : dynamics) {
			if (dynamic.index < index) {
				result = dynamic;
			} else {
				break;
			}
		}
		return result;
	}

	private static DynamicMark nextDynamic(final List<DynamicMark> dynamics, final int index) {
		for (final DynamicMark dynamic : dynamics) {
			if (dynamic.index > index) {
				return dynamic;
			}
		}
		return null;
	}

	private static DynamicMark latestDynamicBefore(final List<DynamicMark> dynamics, final int index) {
		return previousDynamic(dynamics, index);
	}

	private static VarianceMark latestVarianceBefore(final List<VarianceMark> variances, final int index) {
		VarianceMark result = null;
		for (final VarianceMark variance : variances) {
			if (variance.index < index) {
				result = variance;
			} else {
				break;
			}
		}
		return result;
	}

}
