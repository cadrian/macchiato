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

import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.TupletAction;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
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
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestTupletEdit {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void tripletAppliesToThreeEqualNotesWithTimingViewAndUndoRedo() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		final Note n3 = note(NoteDuration.QUARTER, 4f);
		final ScoreEditor editor = build(staff(n1, n2, n3));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			view.restoreSelection(2, 4);
			final UndoableEdit edit = editor.toggleTripletOnSelection();
			assertNotNull(edit);
			assertEquals(3, n1.getDuration().getTupletDivisor());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertEquals(3, n2.getDuration().getTupletDivisor());
			assertEquals(TupletPosition.MIDDLE, n2.getDuration().getTupletPosition());
			assertEquals(3, n3.getDuration().getTupletDivisor());
			assertEquals(TupletPosition.END, n3.getDuration().getTupletPosition());
			assertTupletGroup(editor, n1, n2, n3);
			assertEquals(Q * 2 / 3, view(editor, n1).getDuration());
			assertEquals(2, editor.getStaves().get(0).getSelectionAnchor());
			assertEquals(4, editor.getStaves().get(0).getSelectionEnd());

			editor.undo();
			assertEquals(1, n1.getDuration().getTupletDivisor());
			assertNull(n1.getDuration().getTupletPosition());
			assertNull(n2.getDuration().getTupletPosition());
			assertNull(n3.getDuration().getTupletPosition());
			assertNull(view(editor, n1).getTupletGroup());
			assertEquals(Q, view(editor, n1).getDuration());

			editor.redo();
			assertEquals(3, n1.getDuration().getTupletDivisor());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertTupletGroup(editor, n1, n2, n3);
		});
	}

	@Test
	public void dupletAppliesToTwoEqualNotesWithTimingAndUndoRedo() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		final ScoreEditor editor = build(staff(n1, n2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleTupletOnSelection());
			assertEquals(2, n1.getDuration().getTupletDivisor());
			assertEquals(3, n1.getDuration().getTupletTime());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertEquals(2, n2.getDuration().getTupletDivisor());
			assertEquals(3, n2.getDuration().getTupletTime());
			assertEquals(TupletPosition.END, n2.getDuration().getTupletPosition());
			assertTupletGroup(editor, n1, n2);
			assertEquals(Q * 3 / 2, view(editor, n1).getDuration());

			editor.undo();
			assertEquals(1, n1.getDuration().getTupletDivisor());
			assertEquals(1, n1.getDuration().getTupletTime());
			assertNull(n1.getDuration().getTupletPosition());
			assertEquals(Q, view(editor, n1).getDuration());

			editor.redo();
			assertEquals(TupletPosition.END, n2.getDuration().getTupletPosition());
			assertEquals(Q * 3 / 2, view(editor, n1).getDuration());
		});
	}

	@Test
	public void dupletAppliesToRestAndChordIncludingDuration2() throws Exception {
		final Rest rest = rest(NoteDuration.EIGHTH);
		final Chord chord = chord(NoteDuration.EIGHTH, NoteDuration.EIGHTH);
		final ScoreEditor editor = build(staff(rest, chord));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleTupletOnSelection());
			assertEquals(2, rest.getDuration().getTupletDivisor());
			assertEquals(3, rest.getDuration().getTupletTime());
			assertEquals(TupletPosition.FIRST, rest.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, chord.getDuration().getTupletPosition());
			assertEquals(3, chord.getDuration2().getTupletTime());
			assertEquals(TupletPosition.END, chord.getDuration2().getTupletPosition());
			assertTupletGroup(editor, rest, chord);

			editor.undo();
			assertEquals(1, chord.getDuration2().getTupletTime());
			assertNull(chord.getDuration2().getTupletPosition());
		});
	}

	@Test
	public void mixedGraceNormalSelectionSelectsDupletForTwoNormals() throws Exception {
		final Note normal1 = note(NoteDuration.QUARTER, 0f);
		final Note grace = graceNote(NoteDuration.QUARTER, 1f);
		final Note normal2 = note(NoteDuration.QUARTER, 2f);
		final ScoreEditor editor = build(staff(normal1, grace, normal2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleTupletOnSelection());
			assertEquals(2, normal1.getDuration().getTupletDivisor());
			assertEquals(3, normal1.getDuration().getTupletTime());
			assertEquals(TupletPosition.FIRST, normal1.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, normal2.getDuration().getTupletPosition());
			assertEquals(1, grace.getDuration().getTupletDivisor());
			assertNull(grace.getDuration().getTupletPosition());
		});
	}

	@Test
	public void completeDupletTogglesOffAndUndoRestoresRatio() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		n1.getDuration().setTupletDivisor(2);
		n1.getDuration().setTupletTime(3);
		n1.getDuration().setTupletPosition(TupletPosition.FIRST);
		n2.getDuration().setTupletDivisor(2);
		n2.getDuration().setTupletTime(3);
		n2.getDuration().setTupletPosition(TupletPosition.END);
		final ScoreEditor editor = build(staff(n1, n2));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleTupletOnSelection());
			assertEquals(1, n1.getDuration().getTupletDivisor());
			assertEquals(1, n1.getDuration().getTupletTime());
			assertNull(n1.getDuration().getTupletPosition());
			assertNull(n2.getDuration().getTupletPosition());

			editor.undo();
			assertEquals(2, n1.getDuration().getTupletDivisor());
			assertEquals(3, n1.getDuration().getTupletTime());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, n2.getDuration().getTupletPosition());
		});
	}

	@Test
	public void explicitSpecRequiresMatchingMemberCount() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		final Note n3 = note(NoteDuration.QUARTER, 4f);
		final ScoreEditor editor = build(staff(n1, n2, n3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNull(editor.toggleDupletOnSelection());
			assertFalse(editor.canUndo());
		});
	}

	@Test
	public void tripletAppliesToMixedNotesChordsAndRests() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Rest rest = rest(NoteDuration.EIGHTH);
		final Chord chord = chord(NoteDuration.EIGHTH, NoteDuration.EIGHTH);
		final ScoreEditor editor = build(staff(n1, rest, chord));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleTripletOnSelection());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertEquals(TupletPosition.MIDDLE, rest.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, chord.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, chord.getDuration2().getTupletPosition());
			assertEquals(3, chord.getDuration2().getTupletDivisor());
			assertTupletGroup(editor, n1, rest, chord);

			editor.undo();
			assertNull(rest.getDuration().getTupletPosition());
			assertEquals(1, chord.getDuration2().getTupletDivisor());
			assertNull(chord.getDuration2().getTupletPosition());
		});
	}

	@Test
	public void mixedGraceAndNormalSelectionSkipsGraceNotes() throws Exception {
		final Note normal1 = note(NoteDuration.QUARTER, 0f);
		final Note grace = graceNote(NoteDuration.QUARTER, 1f);
		final Note normal2 = note(NoteDuration.QUARTER, 2f);
		final Note normal3 = note(NoteDuration.QUARTER, 3f);
		final ScoreEditor editor = build(staff(normal1, grace, normal2, normal3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 5);
			assertNotNull(editor.toggleTripletOnSelection());
			assertEquals(TupletPosition.FIRST, normal1.getDuration().getTupletPosition());
			assertEquals(TupletPosition.MIDDLE, normal2.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, normal3.getDuration().getTupletPosition());
			assertNull(grace.getDuration().getTupletPosition());
			assertEquals(1, grace.getDuration().getTupletDivisor());
			assertTupletGroup(editor, normal1, normal2, normal3);
		});
	}

	@Test
	public void graceOnlySelectionIsNoOp() throws Exception {
		final Note g1 = graceNote(NoteDuration.QUARTER, 0f);
		final Note g2 = graceNote(NoteDuration.QUARTER, 1f);
		final Note g3 = graceNote(NoteDuration.QUARTER, 2f);
		final ScoreEditor editor = build(staff(g1, g2, g3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());
			assertNull(g1.getDuration().getTupletPosition());
			assertEquals(1, g1.getDuration().getTupletDivisor());
		});
	}

	@Test
	public void toggleOffCompleteTripletAndInvalidSelectionsAreNoOps() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		final Note n3 = note(NoteDuration.QUARTER, 4f);
		n1.getDuration().setTupletDivisor(3);
		n1.getDuration().setTupletPosition(TupletPosition.FIRST);
		n2.getDuration().setTupletDivisor(3);
		n2.getDuration().setTupletPosition(TupletPosition.MIDDLE);
		n3.getDuration().setTupletDivisor(3);
		n3.getDuration().setTupletPosition(TupletPosition.END);
		final ScoreEditor editor = build(staff(n1, n2, n3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleTripletOnSelection());
			assertEquals(1, n1.getDuration().getTupletDivisor());
			assertNull(n1.getDuration().getTupletPosition());
			assertNull(n2.getDuration().getTupletPosition());
			assertNull(n3.getDuration().getTupletPosition());
			assertNull(view(editor, n1).getTupletGroup());

			editor.undo();
			assertEquals(3, n1.getDuration().getTupletDivisor());
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertTupletGroup(editor, n1, n2, n3);
		});
	}

	@Test
	public void invalidCountDurationAndForeignMetadataAreNoOps() throws Exception {
		final Note a = note(NoteDuration.QUARTER, 0f);
		final Note b = note(NoteDuration.QUARTER, 2f);
		final Note c = note(NoteDuration.HALF, 4f);
		final Note d = note(NoteDuration.QUARTER, 6f);
		final ScoreEditor editor = build(staff(a, b, c, d));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3); // only 2
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());

			editor.getStaves().get(0).restoreSelection(2, 4); // mixed durations
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());

			editor.getStaves().get(0).restoreSelection(2, 5); // 4 elements
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());

			// Partial/foreign metadata in selection is rejected.
			a.getDuration().setTupletDivisor(3);
			a.getDuration().setTupletPosition(TupletPosition.FIRST);
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNull(editor.toggleTripletOnSelection());
			assertFalse(editor.canUndo());
			assertEquals(TupletPosition.FIRST, a.getDuration().getTupletPosition());
		});
	}

	@Test
	public void beamedAndRestContainingTripletsRenderOffscreenWithoutErrors() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Note n2 = note(NoteDuration.EIGHTH, 1f);
		final Note n3 = note(NoteDuration.EIGHTH, 2f);
		final Rest rest = rest(NoteDuration.EIGHTH);
		final Note n4 = note(NoteDuration.EIGHTH, 4f);
		final Note n5 = note(NoteDuration.EIGHTH, 5f);
		final ScoreEditor editor = build(staff(n1, n2, n3, rest, n4, n5));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			assertNotNull(editor.toggleBeamOnSelection());
			assertNotNull(editor.toggleTripletOnSelection());
			editor.getStaves().get(0).restoreSelection(5, 7); // rest, n4, n5
			assertNotNull(editor.toggleTripletOnSelection());
			renderEditor(editor);
			assertNotNull(view(editor, rest).getTupletGroup());
		});
	}

	@Test
	public void beamedDupletAndRestDupletRenderOffscreenWithoutErrors() throws Exception {
		final Note n1 = note(NoteDuration.EIGHTH, 0f);
		final Note n2 = note(NoteDuration.EIGHTH, 1f);
		final Rest rest = rest(NoteDuration.QUARTER);
		final Note n3 = note(NoteDuration.QUARTER, 3f);
		final ScoreEditor editor = build(staff(n1, n2, rest, n3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 3);
			assertNotNull(editor.toggleBeamOnSelection());
			assertNotNull(editor.toggleTupletOnSelection());
			editor.getStaves().get(0).restoreSelection(4, 5);
			assertNotNull(editor.toggleTupletOnSelection());
			renderEditor(editor);
			assertNotNull(view(editor, rest).getTupletGroup());
		});
	}

	@Test
	public void malformedTupletMetadataDegradesGracefullyWhenBuildingAndPainting() throws Exception {
		final Note orphan = note(NoteDuration.QUARTER, 0f);
		orphan.getDuration().setTupletDivisor(3);
		orphan.getDuration().setTupletPosition(TupletPosition.MIDDLE);
		final Note open = note(NoteDuration.QUARTER, 2f);
		open.getDuration().setTupletDivisor(3);
		open.getDuration().setTupletPosition(TupletPosition.FIRST);
		final ScoreEditor editor = build(staff(orphan, open));
		SwingUtilities.invokeAndWait(() -> {
			assertNull(view(editor, orphan).getTupletGroup());
			renderEditor(editor);
		});
	}

	@Test
	public void tupletActionUsesCtrlTAndEditsSelection() throws Exception {
		final Note n1 = note(NoteDuration.QUARTER, 0f);
		final Note n2 = note(NoteDuration.QUARTER, 2f);
		final Note n3 = note(NoteDuration.QUARTER, 4f);
		final ScoreEditor editor = build(staff(n1, n2, n3));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 4);
			final TupletAction action = new TupletAction();
			assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK),
					action.getValue(javax.swing.Action.ACCELERATOR_KEY));
			action.setEditor(editor);
			action.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "triplet"));
			assertEquals(TupletPosition.FIRST, n1.getDuration().getTupletPosition());
			assertEquals(TupletPosition.MIDDLE, n2.getDuration().getTupletPosition());
			assertEquals(TupletPosition.END, n3.getDuration().getTupletPosition());
		});
	}

	private static void renderEditor(final ScoreEditor editor) {
		editor.setSize(1000, 500);
		final BufferedImage image = new BufferedImage(1000, 500, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try {
			editor.paint(g);
		} finally {
			g.dispose();
		}
	}

	private static void assertTupletGroup(final ScoreEditor editor, final VisibleElement... elements) {
		final PositionedMusicalElement first = view(editor, elements[0]);
		final MusicalElementsGroup group = first.getTupletGroup();
		assertNotNull("expected a tuplet group", group);
		for (final VisibleElement element : elements) {
			assertSame(group, view(editor, element).getTupletGroup());
		}
		assertEquals(elements.length, group.getGroupCount());
		assertNotNull("expected tuplet glyphs", group.getGlyphs());
	}

	private static PositionedMusicalElement view(final ScoreEditor editor, final VisibleElement element) {
		for (final StaffEditor staff : editor.getStaves()) {
			final MusicalElement found = staff.findViewElement(element);
			if (found instanceof final PositionedMusicalElement positioned) {
				return positioned;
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

	private static Chord chord(final NoteDuration duration, final NoteDuration duration2) {
		final Chord chord = new Chord();
		chord.setDuration(duration(duration));
		chord.setDuration2(duration(duration2));
		chord.setPosition(0, 0f);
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
