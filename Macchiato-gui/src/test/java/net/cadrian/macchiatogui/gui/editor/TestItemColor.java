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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestItemColor {

	@Test
	public void colorSelectionEditUndoRedoAndEntryDefault() throws Exception {
		final Path file = Files.createTempFile("macchiato-color", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(2, 3);
			assertNotNull(editor.changeColorOnSelection("1"));
			assertEquals("1", score.getStaff(0).getElement(1).getColor());
			assertEquals("1", score.getStaff(0).getElement(2).getColor());
			assertTrue(editor.areSelectedColorsUniform());
			editor.undo();
			assertEquals(null, score.getStaff(0).getElement(1).getColor());
			editor.redo();
			assertEquals("1", score.getStaff(0).getElement(1).getColor());

			context.getToolBarActions().setItemColor("2");
			staff.clearSelection();
			assertNotNull(editor.enterNote());
			final Note inserted = (Note) score.getStaff(0).getElement(0);
			assertEquals("2", inserted.getColor());
		});
	}

}
