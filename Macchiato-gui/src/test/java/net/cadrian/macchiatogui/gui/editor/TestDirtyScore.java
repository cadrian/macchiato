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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestDirtyScore {

	@Test
	public void mutationMarksDirtyAndCleanResets() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor();
			Assert.assertFalse("new editor must start clean", scoreEditor.isDirty());

			scoreEditor.markDirty();
			Assert.assertTrue(scoreEditor.isDirty());

			scoreEditor.markClean();
			Assert.assertFalse(scoreEditor.isDirty());
		});
	}

	@Test
	public void undoAndRedoKeepScoreDirty() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor();

			// move the cursor to the first note, then remove the clef behind it
			scoreEditor.cursorRight();
			scoreEditor.cursorRight();
			Assert.assertNotNull(scoreEditor.removeLeftElement());
			Assert.assertTrue("element removal must mark dirty", scoreEditor.isDirty());

			scoreEditor.undo();
			Assert.assertFalse("undoing back to the saved state clears the dirty flag", scoreEditor.isDirty());

			scoreEditor.redo();
			Assert.assertTrue("redo keeps the score dirty", scoreEditor.isDirty());
		});
	}

	@Test
	public void dirtyListenersAreNotifiedOnTransition() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
				+ "|Note|Dur:4th|Pos:0\n");
		final AtomicInteger calls = new AtomicInteger();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor();
			scoreEditor.addDirtyChangeListener(calls::incrementAndGet);

			scoreEditor.markDirty();
			Assert.assertEquals(1, calls.get());

			scoreEditor.markDirty();
			Assert.assertEquals("no duplicate notification", 1, calls.get());

			scoreEditor.markClean();
			Assert.assertEquals(2, calls.get());
		});
	}

	private static Editor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-dirty", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] scoreEditor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> scoreEditor[0] = new ScoreEditor("test", score, context, null, null, null));
		scoreEditor[0].awaitLayout();
		return new Editor(context, scoreEditor[0]);
	}

	private record Editor(ApplicationContext context, ScoreEditor editor) {
	}

}