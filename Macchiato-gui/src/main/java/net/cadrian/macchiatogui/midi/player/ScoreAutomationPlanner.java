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

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Central automation planner for one staff. Dynamic, tempo and future MPC
 * planners add curves to the same {@link AutomationTimeline} and sample-tick
 * set.
 */
final class ScoreAutomationPlanner {

	record Plan(AutomationTimeline timeline, List<Long> sampleTicks) {
	}

	private ScoreAutomationPlanner() {
	}

	static Plan plan(final Staff staff) {
		final DynamicAutomationPlanner.Plan dynamic = DynamicAutomationPlanner.plan(staff);
		final TempoAutomationPlanner.Plan tempo = TempoAutomationPlanner.plan(staff);
		final MpcAutomationPlanner.Plan mpc = MpcAutomationPlanner.plan(staff);
		final AutomationTimeline timeline = new AutomationTimeline();
		merge(timeline, dynamic.timeline());
		merge(timeline, tempo.timeline());
		merge(timeline, mpc.timeline());
		final Set<Long> ticks = new TreeSet<>();
		ticks.addAll(dynamic.sampleTicks());
		ticks.addAll(tempo.sampleTicks());
		ticks.addAll(mpc.sampleTicks());
		return new Plan(timeline, List.copyOf(ticks));
	}

	private static void merge(final AutomationTimeline target, final AutomationTimeline source) {
		for (final AutomationTarget automationTarget : source.getTargets()) {
			for (final AutomationCurve curve : source.getCurves(automationTarget)) {
				target.addCurve(automationTarget, curve);
			}
		}
	}

}
