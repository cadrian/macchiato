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

import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.NoteEditorBuider;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Builds a detached reader-mode view from the score model's visible staves.
 */
public final class PrintViewBuilder {

	public PrintView build(final ApplicationContext applicationContext, final Score score, final double zoom) {
		final PageSetup pageSetup = score.getProperties().getPageSetup().copy();
		final List<Integer> visibleStaffIndices = new ArrayList<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			final Staff staff = score.getStaff(i);
			if (staff.getProperties().isVisible()) {
				visibleStaffIndices.add(i);
			}
		}
		final SongInfo songInfo = score.getProperties().getSongInfo().copy();
		final PrintViewContext context = new PrintViewContext(applicationContext, pageSetup, songInfo, zoom,
				visibleStaffIndices.size());
		final String previousTypeface = applicationContext.getMusicFont().getTypeface();
		applicationContext.getMusicFont().setTypeface(pageSetup.getNotationTypeface());
		try {
			final NoteEditorBuider builder = new NoteEditorBuider(applicationContext, score);
			final List<StaffEditor> staves = new ArrayList<>(visibleStaffIndices.size());
			for (int printedIndex = 0; printedIndex < visibleStaffIndices.size(); printedIndex++) {
				final int modelIndex = visibleStaffIndices.get(printedIndex);
				final StaffEditor staff = new StaffEditor(applicationContext, context);
				staff.setIndex(printedIndex);
				builder.fillStaff(modelIndex, staff);
				staves.add(staff);
			}
			return new PrintView(context, staves, score.getProperties().getSongInfo().copy());
		} finally {
			applicationContext.getMusicFont().setTypeface(previousTypeface);
		}
	}

}
