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

import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcPoint;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

final class MpcAutomationPlanner {

	record Plan(AutomationTimeline timeline, List<Long> sampleTicks) {
	}

	private record Node(long tick, int value) {
	}

	private MpcAutomationPlanner() {
	}

	static Plan plan(final Staff staff) {
		final AutomationTimeline timeline = new AutomationTimeline();
		final Set<Long> sampleTicks = new TreeSet<>();
		final StaffPlaybackTimeline staffTimeline = StaffPlaybackTimeline.of(staff);
		for (final StaffPlaybackTimeline.Entry entry : staffTimeline.entries()) {
			final VisibleElement element = entry.modelElement();
			if (element instanceof final Mpc mpc) {
				addMpc(timeline, sampleTicks, mpc, entry.startTick());
			}
		}
		return new Plan(timeline, List.copyOf(sampleTicks));
	}

	private static void addMpc(final AutomationTimeline timeline, final Set<Long> sampleTicks, final Mpc mpc,
			final long baseTick) {
		final MpcController controller = mpc.getController();
		if (controller == null) {
			return;
		}
		final AutomationTarget target;
		if (controller.isTempo()) {
			target = AutomationTarget.TEMPO;
		} else if (controller.isPitchBend()) {
			target = AutomationTarget.PITCH_BEND;
		} else {
			target = AutomationTarget.controlChange(controller.getController());
		}

		final long unitTicks = mpc.getTimeResolution().tick;
		final List<List<Node>> segments = new ArrayList<>();
		List<Node> current = new ArrayList<>();
		long previousTick = baseTick;
		boolean first = true;
		for (final MpcPoint point : mpc.getPoints()) {
			if (point.isReset()) {
				if (!current.isEmpty()) {
					segments.add(current);
				}
				current = new ArrayList<>();
				previousTick = baseTick;
				current.add(new Node(baseTick, point.getValue()));
				first = false;
			} else {
				final long start = first ? baseTick : previousTick;
				final long pointTick = start + point.getTimeOffset() * unitTicks;
				current.add(new Node(pointTick, point.getValue()));
				previousTick = pointTick;
				first = false;
			}
		}
		if (!current.isEmpty()) {
			segments.add(current);
		}

		for (final List<Node> segment : segments) {
			if (segment.isEmpty()) {
				continue;
			}
			final boolean absolute = mpc.getStyle() == MpcStyle.ABSOLUTE || segment.size() == 1;
			final List<StepAutomationCurve.Point> points;
			final Set<Long> ticks;
			if (absolute) {
				points = new ArrayList<>();
				for (final Node node : segment) {
					points.add(new StepAutomationCurve.Point(node.tick(), scale(controller, node.value())));
				}
				ticks = StepAutomationCurve.ticksOf(points);
			} else {
				points = new ArrayList<>();
				ticks = new TreeSet<>();
				final long stepTicks = Math.max(1, unitTicks / mpc.getSweepResolution());
				for (int i = 0; i < segment.size(); i++) {
					final Node node = segment.get(i);
					if (i == 0) {
						addStep(points, ticks, node.tick(), scale(controller, node.value()));
					} else {
						final Node previous = segment.get(i - 1);
						final long span = node.tick() - previous.tick();
						if (span <= 0) {
							addStep(points, ticks, node.tick(), scale(controller, node.value()));
							continue;
						}
						final long steps = Math.max(1, (span + stepTicks - 1) / stepTicks);
						for (long step = 1; step <= steps; step++) {
							final long stepTick = step == steps ? node.tick()
									: previous.tick() + step * stepTicks;
							final double ratio = (double) (stepTick - previous.tick()) / span;
							final double value = previous.value()
									+ ratio * (node.value() - previous.value());
							addStep(points, ticks, stepTick, scale(controller, value));
						}
					}
				}
			}
			if (!points.isEmpty()) {
				timeline.addCurve(target, new StepAutomationCurve(points, ticks));
				sampleTicks.addAll(ticks);
			}
		}
	}

	private static void addStep(final List<StepAutomationCurve.Point> points, final Set<Long> ticks,
			final long tick, final double value) {
		points.add(new StepAutomationCurve.Point(tick, value));
		ticks.add(tick);
	}

	private static double scale(final MpcController controller, final double value) {
		if (controller.isPitchBend()) {
			return Math.max(0, Math.min(127, value)) * 16383.0 / 127.0;
		}
		return value;
	}

}
