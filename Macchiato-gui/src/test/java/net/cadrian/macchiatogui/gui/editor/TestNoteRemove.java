package net.cadrian.macchiatogui.gui.editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestNoteRemove {

	@Test
	public void removeTimedElementShiftsSubsequentElementsBack() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.editor.getStaves().get(0);
			// [startBar, clef, noteA, noteB, closingbar]
			final MusicalElement noteA = staff.getElement(2);
			final long noteBTick = staff.getElement(3).getStartTime();
			final long closingBarTick = staff.getElement(4).getStartTime();

			staff.removeElementAt(noteA, 2);

			Assert.assertEquals(4, staff.getElementsCount());
			// noteB slid into noteA's tick, closing bar slid back too
			Assert.assertEquals(noteBTick - NoteDuration.QUARTER.tick, staff.getElement(2).getStartTime());
			Assert.assertEquals(closingBarTick - NoteDuration.QUARTER.tick, staff.getElement(3).getStartTime());
		});
	}

	@Test
	public void removeTimelessElementDoesNotShift() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.editor.getStaves().get(0);
			// [startBar, clef, noteA, barline, noteB, closingbar]
			final MusicalElement barline = staff.getElement(3);
			final long noteBTick = staff.getElement(4).getStartTime();

			staff.removeElementAt(barline, 3);

			Assert.assertEquals(5, staff.getElementsCount());
			// removing a timeless barline must not move any note
			Assert.assertEquals(noteBTick, staff.getElement(3).getStartTime());
		});
	}

	@Test
	public void undoRemoveElementRestoresExactState() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.editor.getStaves().get(0);
			final MusicalElement noteA = staff.getElement(2);
			final long noteATick = noteA.getStartTime();
			final long noteBTick = staff.getElement(3).getStartTime();

			staff.removeElementAt(noteA, 2);
			staff.undoRemoveElementAt(noteA, 2);

			Assert.assertEquals(5, staff.getElementsCount());
			Assert.assertEquals(noteATick, staff.getElement(2).getStartTime());
			Assert.assertEquals(noteBTick, staff.getElement(3).getStartTime());
			Assert.assertSame(staff, noteA.getStaff());
		});
	}

	@Test
	public void removeLeftElementRemovesNoteAndHeaderIsProtected() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// at the header: nothing removable to the left
			cursor.setPosition(staff, 0, scoreEditor.getZoom());
			Assert.assertNull(staff.removeLeftElement(cursor, scoreEditor.getZoom()));
			Assert.assertEquals(5, staff.getElementsCount());

			// just left of the second note: removes the first note
			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			final UndoableEdit edit = staff.removeLeftElement(cursor, scoreEditor.getZoom());
			Assert.assertNotNull(edit);
			Assert.assertEquals(4, staff.getElementsCount());
			Assert.assertEquals("ClefElement", staff.getElement(1).getClass().getSimpleName());
			Assert.assertEquals(BarElement.class, staff.getElement(0).getClass());
		});
	}

	@Test
	public void removeLeftElementCanRemoveTimeSignature() throws Exception {
		final Editor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|TimeSig|Signature:4/4\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor scoreEditor = editor.editor;
			final StaffEditor staff = scoreEditor.getStaves().get(0);
			final Cursor cursor = new Cursor(editor.context, scoreEditor);

			// [startBar, clef, timeSig, noteA, noteB, closingbar]
			// cursor just left of the first note removes the time signature behind it
			cursor.setPosition(staff, staff.getElement(3).getPosition(), scoreEditor.getZoom());
			final UndoableEdit edit = staff.removeLeftElement(cursor, scoreEditor.getZoom());
			Assert.assertNotNull(edit);
			Assert.assertEquals(5, staff.getElementsCount());
			Assert.assertEquals("ClefElement", staff.getElement(1).getClass().getSimpleName());
			Assert.assertEquals("PositionedMusicalElement",
					staff.getElement(2).getClass().getSimpleName());
		});
	}

	private static Editor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-remove", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();
		return new Editor(context, editor[0]);
	}

	private record Editor(ApplicationContext context, ScoreEditor editor) {
	}

}