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
package net.cadrian.macchiatogui.gui.print;

import java.util.List;

/**
 * One printed system: consecutive measures with natural and justified widths.
 */
public record SystemBreak(int index, int firstMeasureIndex, int lastMeasureIndex, long startTick, long endTick,
		List<Measure> measures, List<Double> naturalMeasureWidths, List<Double> measureWidths, double naturalWidth,
		double width, boolean ragged, SystemStartState startState, boolean startNewPage) {

	public SystemBreak {
		measures = List.copyOf(measures);
		naturalMeasureWidths = List.copyOf(naturalMeasureWidths);
		measureWidths = List.copyOf(measureWidths);
	}

}
