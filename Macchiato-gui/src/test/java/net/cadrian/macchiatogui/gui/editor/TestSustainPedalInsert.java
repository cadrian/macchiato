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

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestSustainPedalInsert {

	@Test
	public void downPedalInsertedBeforeFirstElement() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staffEditor = editor.getStaves().get(0);
			final Staff model = staffEditor.getModelStaff();
			final int before = model.getElementsCount();

			final UndoableEdit edit = editor.insertSustainPedal(SustainPedal.Status.Down);

			Assert.assertNotNull(edit);
			final SustainPedal pedal = (SustainPedal) model.getElement(0);
			Assert.assertEquals(SustainPedal.Status.Down, pedal.getStatus());
			Assert.assertTrue(pedal.isWide());
			Assert.assertEquals(0.0f, pedal.getPosition(0), 0.0f);
			Assert.assertEquals(before + 1, model.getElementsCount());
			// view: synthetic start bar then the pedal element
			final StaffEditor rebuilt = editor.getStaves().get(0);
			Assert.assertEquals("BarElement", rebuilt.getElement(0).getClass().getSimpleName());
			Assert.assertEquals(SustainPedalElement.class, rebuilt.getElement(1).getClass());

			edit.undo();
			Assert.assertEquals(before, model.getElementsCount());

			edit.redo();
			Assert.assertEquals(before + 1, model.getElementsCount());
			Assert.assertEquals(SustainPedal.Status.Down, ((SustainPedal) model.getElement(0)).getStatus());
		});
	}

	@Test
	public void editPedalStatusReplacesInPlace() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getStaves().get(0).getModelStaff();
			editor.insertSustainPedal(SustainPedal.Status.Down);

			final StaffEditor rebuilt = editor.getStaves().get(0);
			Assert.assertEquals("BarElement", rebuilt.getElement(0).getClass().getSimpleName());
			final SustainPedalElement element = (SustainPedalElement) rebuilt.getElement(1);

			final UndoableEdit edit = editor.editSustainPedal(element, SustainPedal.Status.Released);

			Assert.assertNotNull(edit);
			final SustainPedal pedal = (SustainPedal) model.getElement(0);
			Assert.assertEquals(SustainPedal.Status.Released, pedal.getStatus());
			Assert.assertTrue(pedal.isWide());

			edit.undo();
			Assert.assertEquals(SustainPedal.Status.Down, ((SustainPedal) model.getElement(0)).getStatus());

			edit.redo();
			Assert.assertEquals(SustainPedal.Status.Released, ((SustainPedal) model.getElement(0)).getStatus());
		});
	}

	@Test
	public void releasedPedalKeepsStatus() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getStaves().get(0).getModelStaff();

			final UndoableEdit edit = editor.insertSustainPedal(SustainPedal.Status.Released);

			Assert.assertNotNull(edit);
			Assert.assertEquals(SustainPedal.Status.Released, ((SustainPedal) model.getElement(0)).getStatus());
		});
	}

	@Test
	public void insertPedalUsesDialogModelProperties() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getStaves().get(0).getModelStaff();
			final SustainPedal pedal = new SustainPedal();
			pedal.setStatus(SustainPedal.Status.Released);
			pedal.setPosition(0, 3.5f);
			pedal.setWide(false);
			pedal.setVisibility(Visibility.NEVER);
			pedal.setColor("2");

			final UndoableEdit edit = editor.insertSustainPedal(pedal);

			Assert.assertNotNull(edit);
			final SustainPedal inserted = (SustainPedal) model.getElement(0);
			Assert.assertEquals(SustainPedal.Status.Released, inserted.getStatus());
			Assert.assertEquals(3.5f, inserted.getPosition(0), 0f);
			Assert.assertFalse(inserted.isWide());
			Assert.assertEquals(Visibility.NEVER, inserted.getVisibility());
			Assert.assertEquals("2", inserted.getColor());
		});
	}

	@Test
	public void editPedalUsesDialogModelProperties() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getStaves().get(0).getModelStaff();
			editor.insertSustainPedal(SustainPedal.Status.Down);

			final StaffEditor rebuilt = editor.getStaves().get(0);
			final SustainPedalElement element = (SustainPedalElement) rebuilt.getElement(1);
			final SustainPedal updated = new SustainPedal();
			updated.setStatus(SustainPedal.Status.Released);
			updated.setPosition(0, -2.5f);
			updated.setWide(false);
			updated.setVisibility(Visibility.ALWAYS);
			updated.setColor("5");

			final UndoableEdit edit = editor.editSustainPedal(element, updated);

			Assert.assertNotNull(edit);
			final SustainPedal edited = (SustainPedal) model.getElement(0);
			Assert.assertEquals(SustainPedal.Status.Released, edited.getStatus());
			Assert.assertEquals(-2.5f, edited.getPosition(0), 0f);
			Assert.assertFalse(edited.isWide());
			Assert.assertEquals(Visibility.ALWAYS, edited.getVisibility());
			Assert.assertEquals("5", edited.getColor());

			edit.undo();
			final SustainPedal restored = (SustainPedal) model.getElement(0);
			Assert.assertEquals(SustainPedal.Status.Down, restored.getStatus());
			Assert.assertTrue(restored.isWide());
		});
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-pedal", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}