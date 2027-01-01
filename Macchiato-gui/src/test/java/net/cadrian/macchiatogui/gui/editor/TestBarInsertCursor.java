package net.cadrian.macchiatogui.gui.editor;

import java.awt.KeyboardFocusManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestBarInsertCursor {

	@Test
	public void insertsBarAtCursorBetweenNotes() throws Exception {
		final Path file = Files.createTempFile("macchiato-bar-cursor", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		final ScoreEditor editor = holder[0];
		Assert.assertTrue(editor.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS).isEmpty());
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			double between = staff.getNextPosition(staff.getElement(2).getPosition());
			editor.getScoreCursor().setPosition(staff, between, editor.getZoom());
			final var edit = editor.insertBarLine();
			Assert.assertNotNull(edit);
		});
		editor.awaitLayout();
		final Staff model = editor.getStaves().get(0).getModelStaff();
		int barIndex = -1;
		int note2Index = -1;
		for (int i = 0; i < model.getElementsCount(); i++) {
			if (model.getElement(i) instanceof Bar) barIndex = i;
			if (model.getElement(i) instanceof Note && note2Index < 0) {
				if (i > 1) note2Index = i;
			}
		}
		// expect clef, note, bar, note
		Assert.assertEquals(2, barIndex);
		Assert.assertEquals(3, note2Index);
		Assert.assertTrue(model.getElement(0) instanceof Clef);
		Assert.assertTrue(model.getElement(1) instanceof Note);
	}

	@Test
	public void ignoresBarInsertAtStaffEnd() throws Exception {
		final Path file = Files.createTempFile("macchiato-bar-end", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		final ScoreEditor editor = holder[0];
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final double end = staff.getNextPosition(staff.getElement(2).getPosition());
			editor.getScoreCursor().setPosition(staff, end, editor.getZoom());
			Assert.assertNull(editor.insertBarLine());
		});
		final Staff model = editor.getStaves().get(0).getModelStaff();
		for (int i = 0; i < model.getElementsCount(); i++) {
			Assert.assertFalse(model.getElement(i) instanceof Bar);
		}
	}
}
