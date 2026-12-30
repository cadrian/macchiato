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
 * Placed system on a page. Time-slice event positions are local to contentX.
 */
public record PrintSystem(int index, PagedSystem pagedSystem, double contentX, double y, double height,
		double width, double labelColumnWidth, List<PrintStaffLayout> staffLayouts, boolean staffLabelsShown,
		boolean separatorAfter) {

	public PrintSystem {
		staffLayouts = List.copyOf(staffLayouts);
	}

	public long startTick() {
		return pagedSystem.breakInfo().startTick();
	}

	public long endTick() {
		return pagedSystem.breakInfo().endTick();
	}

}
