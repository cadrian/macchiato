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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.BeamAction;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestBeamEdit {

	@Test
	public void beamSelectedNotesAndChordsWithUndoRedoAndSelectionPreserved() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Chord c = chord(NoteDuration.EIGHTH, 2f);
		final Note n2 = note(NoteDuration.EIGHTH, 4f);
		final ScoreEditor editor = build(staff(n1, c, n2));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			view.restoreSelection(2, 4);

			final UndoableEdit edit = editor.toggleBeamOnSelection();
			assertNotNull(edit);
			assertEquals(BeamPosition.FIRST, n1.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, c.getBeamPosition());
			assertEquals(BeamPosition.END, n2.getBeamPosition());
			assertBeamGroup(editor, n1, c, n2);
			assertEquals(2, editor.getStaves().get(0).getSelectionAnchor());
			assertEquals(4, editor.getStaves().get(0).getSelectionEnd());

			editor.undo();
			assertNull(n1.getBeamPosition());
			assertNull(c.getBeamPosition());
			assertNull(n2.getBeamPosition());
			assertNull(view(editor, n1).getBeamGroup());
			assertTrue(editor.getStaves().get(0).hasSelection());

			editor.redo();
			assertEquals(BeamPosition.FIRST, n1.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, c.getBeamPosition());
			assertEquals(BeamPosition.END, n2.getBeamPosition());
			assertBeamGroup(editor, n1, c, n2);
		});
	}

	@Test
	public void mixedGraceAndNormalSelectionSkipsGraceNotes() throws Exception {
		final Note normal1 = note(NoteDuration.EIGHTH, 0f);
		final Note grace = graceNote(NoteDuration.EIGHTH, 1f);
		final Note normal2 = note(NoteDuration.EIGHTH, 2f);
		final Note normal3 = note(NoteDuration.EIGHTH, 3f);
		final ScoreEditor editor = build(staff(normal1, grace, normal2, normal3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 5);
			assertNotNull(editor.toggleBeamOnSelection());
			assertEquals(BeamPosition.FIRST, normal1.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, normal2.getBeamPosition());
			assertEquals(BeamPosition.END, normal3.getBeamPosition());
			assertNull("mixed selection must skip grace notes", grace.getBeamPosition());
			assertNotNull(view(editor, normal1).getBeamGroup());
			assertEquals(3, view(editor, normal1).getBeamGroup().getGroupCount());
			assertNull(view(editor, grace).getBeamGroup());
		});
	}

	@Test
	public void graceOnlySelectionStillBeamsGraceGroup() throws Exception {
		final Note grace1 = graceNote(NoteDuration.EIGHTH, 0f);
		final Note grace2 = graceNote(NoteDuration.EIGHTH, 2f);
		final ScoreEditor editor = build(staff(grace1, grace2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleBeamOnSelection());
			assertEquals(BeamPosition.FIRST, grace1.getBeamPosition());
			assertEquals(BeamPosition.END, grace2.getBeamPosition());
			assertNotNull(view(editor, grace1).getBeamGroup());
			assertSame(view(editor, grace1).getBeamGroup(), view(editor, grace2).getBeamGroup());
			assertEquals(2, view(editor, grace1).getBeamGroup().getGroupCount());
		});
	}

	@Test
	public void beamGroupSpansSelectedRests() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Rest rest = rest(NoteDuration.EIGHTH);
		final Note n2 = note(NoteDuration.EIGHTH, 2f);
		final ScoreEditor editor = build(staff(n1, rest, n2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleBeamOnSelection());
			assertEquals(BeamPosition.FIRST, n1.getBeamPosition());
			assertEquals(BeamPosition.END, n2.getBeamPosition());
			assertBeamGroup(editor, n1, n2);
		});
	}

	@Test
	public void invalidSelectionsAreNoOpsWithoutUndo() throws Exception {
		final Note single = note(NoteDuration.EIGHTH, 0f);
		final Note quarter = note(NoteDuration.QUARTER, 0f);
		final Note eighth = note(NoteDuration.EIGHTH, 2f);
		final Rest rest1 = rest(NoteDuration.EIGHTH);
		final Rest rest2 = rest(NoteDuration.EIGHTH);
		final ScoreEditor editor = build(staff(single, quarter, eighth, rest1, rest2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNull(editor.toggleBeamOnSelection());
			assertFalse(editor.canUndo());

			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNull("quarter is not beamable", editor.toggleBeamOnSelection());
			assertFalse(editor.canUndo());

			editor.getStaves().get(0).restoreSelection(5, 6);
			assertNull("rests only are not beamable", editor.toggleBeamOnSelection());
			assertFalse(editor.canUndo());

			editor.getStaves().get(0).restoreSelection(4, 4);
			assertNull("mixed quarter/eighth across selection is rejected", editor.toggleBeamOnSelection());
			assertFalse(editor.canUndo());
			assertNull(single.getBeamPosition());
			assertNull(eighth.getBeamPosition());
		});
	}

	@Test
	public void togglingOffACompleteGroupClearsAndUndoRestores() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Note n2 = note(NoteDuration.EIGHTH, 1f);
		final Note n3 = note(NoteDuration.EIGHTH, 2f);
		n1.setBeamPosition(BeamPosition.FIRST);
		n2.setBeamPosition(BeamPosition.MIDDLE);
		n3.setBeamPosition(BeamPosition.END);
		final ScoreEditor editor = build(staff(n1, n2, n3));
		SwingUtilities.invokeAndWait(() -> {
			assertBeamGroup(editor, n1, n2, n3);
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleBeamOnSelection());
			assertNull(n1.getBeamPosition());
			assertNull(n2.getBeamPosition());
			assertNull(n3.getBeamPosition());
			assertNull(view(editor, n1).getBeamGroup());

			editor.undo();
			assertEquals(BeamPosition.FIRST, n1.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, n2.getBeamPosition());
			assertEquals(BeamPosition.END, n3.getBeamPosition());
			assertBeamGroup(editor, n1, n2, n3);
		});
	}

	@Test
	public void unbeamingSubsetSplitsOldGroupAndReencodesRemainingRuns() throws Exception {
		final Note a = note(NoteDuration.EIGHTH, 0f);
		final Note b = note(NoteDuration.EIGHTH, 1f);
		final Note c = note(NoteDuration.EIGHTH, 2f);
		final Note d = note(NoteDuration.EIGHTH, 3f);
		final Note e = note(NoteDuration.EIGHTH, 4f);
		a.setBeamPosition(BeamPosition.FIRST);
		b.setBeamPosition(BeamPosition.MIDDLE);
		c.setBeamPosition(BeamPosition.MIDDLE);
		d.setBeamPosition(BeamPosition.MIDDLE);
		e.setBeamPosition(BeamPosition.END);
		final ScoreEditor editor = build(staff(a, b, c, d, e));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(3, 4); // b, c
			assertNotNull(editor.toggleBeamOnSelection());
			assertNull(a.getBeamPosition());
			assertNull(b.getBeamPosition());
			assertNull(c.getBeamPosition());
			assertEquals(BeamPosition.FIRST, d.getBeamPosition());
			assertEquals(BeamPosition.END, e.getBeamPosition());
			assertBeamGroup(editor, d, e);
		});
	}

	@Test
	public void severalBeamGroupsUnbeamAllFirstThenBeamOnNextShortcut() throws Exception {
		final Note a = note(NoteDuration.EIGHTH, 0f);
		final Note b = note(NoteDuration.EIGHTH, 1f);
		final Note c = note(NoteDuration.EIGHTH, 2f);
		final Note d = note(NoteDuration.EIGHTH, 3f);
		a.setBeamPosition(BeamPosition.FIRST);
		b.setBeamPosition(BeamPosition.END);
		c.setBeamPosition(BeamPosition.FIRST);
		d.setBeamPosition(BeamPosition.END);
		final ScoreEditor editor = build(staff(a, b, c, d));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 5); // both groups
			assertNotNull(editor.toggleBeamOnSelection());
			assertNull(a.getBeamPosition());
			assertNull(b.getBeamPosition());
			assertNull(c.getBeamPosition());
			assertNull(d.getBeamPosition());
			assertNull(view(editor, a).getBeamGroup());

			assertNotNull(editor.toggleBeamOnSelection());
			assertEquals(BeamPosition.FIRST, a.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, b.getBeamPosition());
			assertEquals(BeamPosition.MIDDLE, c.getBeamPosition());
			assertEquals(BeamPosition.END, d.getBeamPosition());
			assertBeamGroup(editor, a, b, c, d);
		});
	}

	@Test
	public void malformedExistingMarkersAreRecoveredOnSelectedNotes() throws Exception {
		final Note a = note(NoteDuration.EIGHTH, 0f);
		final Note b = note(NoteDuration.EIGHTH, 1f);
		a.setBeamPosition(BeamPosition.FIRST);
		b.setBeamPosition(BeamPosition.MIDDLE);
		final ScoreEditor editor = build(staff(a, b));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleBeamOnSelection());
			assertEquals(BeamPosition.FIRST, a.getBeamPosition());
			assertEquals(BeamPosition.END, b.getBeamPosition());
			assertBeamGroup(editor, a, b);
		});
	}

	@Test
	public void beamEditLeavesOtherStaffUntouched() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Note n2 = note(NoteDuration.EIGHTH, 1f);
		final Note other1 = note(NoteDuration.EIGHTH, 0f);
		final Note other2 = note(NoteDuration.EIGHTH, 1f);
		other1.setBeamPosition(BeamPosition.FIRST);
		other2.setBeamPosition(BeamPosition.END);
		final Staff staff0 = staff(n1, n2);
		final Staff staff1 = staff(other1, other2);
		final ScoreEditor editor = build(staff0, staff1);
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor otherView = editor.getStaves().get(1);
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleBeamOnSelection());
			assertSame(otherView, editor.getStaves().get(1));
			assertEquals(BeamPosition.FIRST, other1.getBeamPosition());
			assertEquals(BeamPosition.END, other2.getBeamPosition());
			assertSame(view(editor, other1).getBeamGroup(), view(editor, other2).getBeamGroup());
		});
	}

	@Test
	public void beamActionUsesCtrlBAndEditsSelection() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Note n2 = note(NoteDuration.EIGHTH, 1f);
		final ScoreEditor editor = build(staff(n1, n2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			final BeamAction action = new BeamAction();
			assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK),
					action.getValue(javax.swing.Action.ACCELERATOR_KEY));
			action.setEditor(editor);
			action.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "beam"));
			assertEquals(BeamPosition.FIRST, n1.getBeamPosition());
			assertEquals(BeamPosition.END, n2.getBeamPosition());
		});
	}

	private static void assertBeamGroup(final ScoreEditor editor, final SoundingElement... elements) {
		final PositionedMusicalElement first = view(editor, elements[0]);
		assertNotNull("expected a beam group", first.getBeamGroup());
		for (final SoundingElement element : elements) {
			final PositionedMusicalElement view = view(editor, element);
			assertSame(first.getBeamGroup(), view.getBeamGroup());
		}
		assertEquals(elements.length, first.getBeamGroup().getGroupCount());
	}

	private static PositionedMusicalElement view(final ScoreEditor editor, final SoundingElement element) {
		if (element instanceof Note || element instanceof Chord) {
			for (final StaffEditor staff : editor.getStaves()) {
				final MusicalElement found = staff.findViewElement(element);
				if (found instanceof final PositionedMusicalElement positioned) {
					return positioned;
				}
			}
		}
		throw new AssertionError("No view element for " + element);
	}

	private static ScoreEditor build(final Staff... staves) throws Exception {
		final Score score = new Score("test");
		for (final Staff staff : staves) {
			score.addStaff(staff);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Staff staff(final VisibleElement... elements) {
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		for (final VisibleElement element : elements) {
			staff.addElement(element);
		}
		return staff;
	}

	private static Note note(final NoteDuration duration, final float position) {
		final Note note = new Note();
		note.setDuration(duration(duration));
		note.setPosition(0, position);
		return note;
	}

	private static Note graceNote(final NoteDuration duration, final float position) {
		final Note note = note(duration, position);
		note.addArticulation(Articulation.GRACE);
		return note;
	}

	private static Chord chord(final NoteDuration duration, final float position) {
		final Chord chord = new Chord();
		chord.setDuration(duration(duration));
		chord.setPosition(0, position);
		return chord;
	}

	private static Rest rest(final NoteDuration duration) {
		final Rest rest = new Rest();
		rest.setDuration(duration(duration));
		rest.setPosition(0, 0f);
		return rest;
	}

	private static Duration duration(final NoteDuration noteDuration) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return duration;
	}

}
