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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class AutomationTimeline {

	private final Map<AutomationTarget, List<AutomationCurve>> curves = new LinkedHashMap<>();

	void addCurve(final AutomationTarget target, final AutomationCurve curve) {
		curves.computeIfAbsent(target, k -> new ArrayList<>()).add(curve);
	}

	List<AutomationTarget> getTargets() {
		return List.copyOf(curves.keySet());
	}

	List<AutomationCurve> getCurves(final AutomationTarget target) {
		return Collections.unmodifiableList(curves.getOrDefault(target, List.of()));
	}

	boolean hasCurveAt(final AutomationTarget target, final long tick) {
		for (final AutomationCurve curve : curves.getOrDefault(target, List.of())) {
			if (tick >= curve.getStartTick() && tick <= curve.getEndTick()) {
				return true;
			}
		}
		return false;
	}

	double valueAt(final AutomationTarget target, final long tick, final double defaultValue) {
		final List<AutomationCurve> list = curves.get(target);
		if (list != null) {
			for (int i = list.size() - 1; i >= 0; i--) {
				final AutomationCurve curve = list.get(i);
				if (tick >= curve.getStartTick() && tick <= curve.getEndTick()) {
					return curve.valueAt(tick);
				}
			}
		}
		return defaultValue;
	}

}
