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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestStaffPlaybackStart {

	@Test
	public void insertionTickAndMeasureStartsFollowStaffElements() throws Exception {
		final Path file = Files.createTempFile("macchiato-play-start", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor[0].getStaves().get(0);
			final long q = NoteDuration.Tick.QUARTER;
			assertEquals(List.of(0L, q), staff.getMeasureStartTicks());
			final double firstNote = staff.getElement(2).getPosition();
			final double secondNote = staff.getElement(4).getPosition();
			final double thirdNote = staff.getElement(5).getPosition();
			final double closingBar = staff.getElement(6).getPosition();
			assertEquals(0, staff.getInsertionStartTime(firstNote));
			assertEquals(q, staff.getInsertionStartTime(secondNote));
			assertEquals(2 * q, staff.getInsertionStartTime(thirdNote));
			assertEquals(3 * q, staff.getInsertionStartTime(closingBar));
		});
	}

}
