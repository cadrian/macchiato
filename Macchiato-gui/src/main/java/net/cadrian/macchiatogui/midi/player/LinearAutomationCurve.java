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

final class LinearAutomationCurve implements AutomationCurve {

	record Point(long tick, double value) {
	}

	private final List<Point> points;

	LinearAutomationCurve(final List<Point> points) {
		if (points == null || points.isEmpty()) {
			throw new IllegalArgumentException("automation curve needs at least one point");
		}
		final List<Point> sorted = new ArrayList<>(points);
		sorted.sort(Comparator.comparingLong(Point::tick));
		for (int i = 1; i < sorted.size(); i++) {
			if (sorted.get(i).tick() < sorted.get(i - 1).tick()) {
				throw new IllegalArgumentException("automation points must be sorted");
			}
		}
		this.points = List.copyOf(sorted);
	}

	static LinearAutomationCurve ramp(final long startTick, final double startValue, final long endTick,
			final double endValue) {
		return new LinearAutomationCurve(List.of(new Point(startTick, startValue), new Point(endTick, endValue)));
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
		final int last = points.size() - 1;
		if (tick >= points.get(last).tick()) {
			return points.get(last).value();
		}
		for (int i = 1; i <= last; i++) {
			final Point right = points.get(i);
			if (tick <= right.tick()) {
				final Point left = points.get(i - 1);
				final long span = right.tick() - left.tick();
				if (span == 0) {
					return right.value();
				}
				final double ratio = (double) (tick - left.tick()) / span;
				return left.value() + ratio * (right.value() - left.value());
			}
		}
		return points.get(last).value();
	}

}
