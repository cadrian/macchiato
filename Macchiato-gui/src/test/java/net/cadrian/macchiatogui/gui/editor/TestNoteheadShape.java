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
import static org.junit.Assert.assertNotNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestNoteheadShape {

	@Test
	public void noteheadShapesParseAndEditWithUndo() throws Exception {
		final Path file = Files.createTempFile("macchiato-notehead", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0|Opts:Notehead=X\n"
					+ "|Note|Dur:4th|Pos:0|Opts:Notehead=Diamond\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		assertEquals(NoteheadShape.X, ((Note) score.getStaff(0).getElement(1)).getNoteheadShape());
		assertEquals(NoteheadShape.DIAMOND, ((Note) score.getStaff(0).getElement(2)).getNoteheadShape());

		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 2);
			final Note first = (Note) score.getStaff(0).getElement(1);
			assertNotNull(editor.selectNoteheadShapeOnSelection(NoteheadShape.BLANK));
			assertEquals(NoteheadShape.BLANK, first.getNoteheadShape());
			editor.undo();
			assertEquals(NoteheadShape.X, first.getNoteheadShape());
			editor.redo();
			assertEquals(NoteheadShape.BLANK, first.getNoteheadShape());
		});
	}

}
