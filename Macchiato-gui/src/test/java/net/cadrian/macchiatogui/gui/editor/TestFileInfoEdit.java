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
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestFileInfoEdit {

	@Test
	public void fileInfoEditUpdatesModelAndUndoRedo() throws Exception {
		final Path file = Files.createTempFile("macchiato-fileinfo", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|SongInfo|Title:\"Old\"|Author:\"A\"|Lyricist:\"L\"\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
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
			final SongInfo updated = new SongInfo();
			updated.setTitle("New Title");
			updated.setAuthor("New Author");
			updated.setLyricist("New Lyricist");
			updated.setCopyright1("(c) 2026");
			updated.setCopyright2("License");
			updated.setComments("Line 1\nLine 2");
			final var edit = editor.editFileInfo(updated);
			assertNotNull(edit);
			final SongInfo model = editor.getScore().getProperties().getSongInfo();
			assertEquals("New Title", model.getTitle());
			assertEquals("New Lyricist", model.getLyricist());
			assertEquals("(c) 2026", model.getCopyright1());
			assertEquals("Line 1\nLine 2", model.getComments());
			assertTrue(editor.isDirty());
			editor.undo();
			assertEquals("Old", model.getTitle());
			assertEquals("L", model.getLyricist());
			editor.redo();
			assertEquals("New Title", model.getTitle());
		});
	}

}
