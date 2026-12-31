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

import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.nwc.model.BarStyle;

/**
 * One system after per-system constraint solving and horizontal justification.
 */
public record PagedSystem(SystemBreak breakInfo, List<TimeSlice> timeSlices, double naturalWidth, double width,
		BarStyle openRepeatAtStart, boolean openRepeatDeferredAtEnd, List<PrintStaffGap> staffGaps,
		List<StaffEditor> staves) {

	public PagedSystem {
		timeSlices = List.copyOf(timeSlices);
		staffGaps = List.copyOf(staffGaps);
		staves = List.copyOf(staves);
	}

}
