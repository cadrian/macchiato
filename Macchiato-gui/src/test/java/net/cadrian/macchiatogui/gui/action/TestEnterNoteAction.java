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
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestEnterNoteAction {

	@Test
	public void enterNoteActionInsertsNoteWithoutOpeningDialog() throws Exception {
		final Path file = Files.createTempFile("macchiato-enter-note", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		try {
			final ScoreEditor[] editor = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
			editor[0].awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final int before = editor[0].getStaves().get(0).getModelStaff().getElementsCount();
				final EnterNoteAction action = new EnterNoteAction();
				action.setEditor(editor[0]);
				action.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "enterNote"));
				Assert.assertEquals(before + 1, editor[0].getStaves().get(0).getModelStaff().getElementsCount());
			});
		} finally {
			context.getMidiPortManager().shutdown();
		}
	}

}
