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
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

final class StepAutomationCurve implements AutomationCurve {

	record Point(long tick, double value) {
	}

	private final List<Point> points;
	private final Set<Long> emittedTicks;

	StepAutomationCurve(final List<Point> points, final Set<Long> emittedTicks) {
		if (points == null || points.isEmpty()) {
			throw new IllegalArgumentException("automation curve needs at least one point");
		}
		final List<Point> sorted = new ArrayList<>(points);
		sorted.sort(Comparator.comparingLong(Point::tick));
		this.points = List.copyOf(sorted);
		this.emittedTicks = Set.copyOf(emittedTicks);
	}

	@Override
	public long getStartTick() {
		return points.get(0).tick();
	}

	@Override
	public long getEndTick() {
		return points.get(points.size() - 1).tick();
	}

	@Override
	public double valueAt(final long tick) {
		if (tick <= points.get(0).tick()) {
			return points.get(0).value();
		}
		double result = points.get(0).value();
		for (final Point point : points) {
			if (point.tick() > tick) {
				break;
			}
			result = point.value();
		}
		return result;
	}

	@Override
	public boolean emitsAt(final long tick) {
		return emittedTicks.contains(tick);
	}

	static Set<Long> ticksOf(final List<Point> points) {
		final Set<Long> result = new TreeSet<>();
		for (final Point point : points) {
			result.add(point.tick());
		}
		return result;
	}

}
