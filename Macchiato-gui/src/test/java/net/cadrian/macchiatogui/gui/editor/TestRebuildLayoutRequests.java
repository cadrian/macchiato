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
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestRebuildLayoutRequests {

	@Test
	public void bulkRebuildSchedulesOneLayoutRequest() throws Exception {
		final ScoreEditor editor = build();
		editor.resetLayoutRequestCount();
		SwingUtilities.invokeAndWait(editor::rebuild);
		editor.awaitLayout();
		assertEquals(1L, editor.getLayoutRequestCount());
	}

	@Test
	public void selectionEditSchedulesOneLayoutRequest() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> editor.getStaves().get(0).restoreSelection(2, 2));
		editor.resetLayoutRequestCount();
		SwingUtilities.invokeAndWait(() -> editor.changeDurationOnSelection(NoteDuration.HALF));
		editor.awaitLayout();
		assertEquals(1L, editor.getLayoutRequestCount());
	}

	private static ScoreEditor build() throws Exception {
		final Score score = new Score("test");
		for (int s = 0; s < 3; s++) {
			final Staff staff = new Staff();
			staff.addElement(new Clef());
			for (int i = 0; i < 20; i++) {
				staff.addElement(note());
			}
			score.addStaff(staff);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

}
