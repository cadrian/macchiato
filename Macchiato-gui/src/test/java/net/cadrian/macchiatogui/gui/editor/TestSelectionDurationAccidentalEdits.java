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
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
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

public class TestSelectionDurationAccidentalEdits {

	@Test
	public void durationEditAppliesToUniformNoteRestAndChord() throws Exception {
		final Note note = note(NoteDuration.QUARTER, 0f);
		note.getDuration().setDotted(1);
		note.getDuration().setTupletDivisor(3);
		final Rest rest = rest(NoteDuration.QUARTER);
		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		final ScoreEditor editor = build(staff(note, rest, chord));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			view.restoreSelection(2, 4);

			assertTrue(editor.areSelectedDurationsUniform());
			final UndoableEdit edit = editor.changeDurationOnSelection(NoteDuration.HALF);
			assertNotNull(edit);
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
			assertEquals(1, note.getDuration().getDotted());
			assertEquals(3, note.getDuration().getTupletDivisor());
			assertEquals(NoteDuration.HALF, rest.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, chord.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, chord.getDuration2().getDuration());

			final StaffEditor rebuilt = editor.getStaves().get(0);
			assertTrue(rebuilt.hasSelection());
			assertEquals(2, rebuilt.getSelectionAnchor());
			assertEquals(4, rebuilt.getSelectionEnd());
			assertEquals(NoteDuration.HALF,
					((PositionedMusicalElement) rebuilt.findViewElement(note)).getNoteHeads().get(0)
							.getItemDuration().getDuration());

			editor.undo();
			assertEquals(NoteDuration.QUARTER, note.getDuration().getDuration());
			assertEquals(1, note.getDuration().getDotted());
			assertEquals(3, note.getDuration().getTupletDivisor());
			assertEquals(NoteDuration.QUARTER, rest.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, chord.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, chord.getDuration2().getDuration());

			editor.redo();
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
		});
	}

	@Test
	public void durationEditFiresSingleSelectionChange() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note(NoteDuration.QUARTER, 0f));
		score.addStaff(staff);
		final ScoreEditor editor = build(score);
		final int[] changes = new int[1];
		SwingUtilities.invokeAndWait(() -> {
			editor.addSelectionListener(() -> changes[0]++);
			editor.getStaves().get(0).restoreSelection(2, 2);
			changes[0] = 0;
			assertNotNull(editor.changeDurationOnSelection(NoteDuration.HALF));
			assertEquals(1, changes[0]);
			editor.undo();
			assertEquals(2, changes[0]);
			editor.redo();
			assertEquals(3, changes[0]);
		});
	}

	@Test
	public void durationEditRebuildsOnlyAffectedStaff() throws Exception {
		final Score score = new Score("test");
		for (int s = 0; s < 2; s++) {
			final Staff staff = new Staff();
			staff.addElement(new Clef());
			staff.addElement(note(NoteDuration.QUARTER, 0f));
			score.addStaff(staff);
		}
		final ScoreEditor editor = build(score);
		final Note modelNote = (Note) score.getStaff(0).getElement(1);
		final StaffEditor[] oldStaff0 = new StaffEditor[1];
		final StaffEditor[] staff1 = new StaffEditor[1];
		final double[] cursorPosition = new double[1];
		SwingUtilities.invokeAndWait(() -> {
			oldStaff0[0] = editor.getStaves().get(0);
			staff1[0] = editor.getStaves().get(1);
			oldStaff0[0].restoreSelection(2, 2);
			final double notePosition = oldStaff0[0].getElement(2).getPosition();
			editor.getScoreCursor().setPosition(oldStaff0[0], notePosition, editor.getZoom());
			cursorPosition[0] = editor.getScoreCursor().getPosition();
			assertNotNull(editor.changeDurationOnSelection(NoteDuration.HALF));
			assertNotSame(oldStaff0[0], editor.getStaves().get(0));
			assertSame(staff1[0], editor.getStaves().get(1));
			assertEquals(NoteDuration.HALF, modelNote.getDuration().getDuration());
			assertEquals(cursorPosition[0], editor.getScoreCursor().getPosition(), 0.001);
			assertTrue(editor.getStaves().get(0).hasSelection());

			editor.undo();
			assertSame(staff1[0], editor.getStaves().get(1));
			assertEquals(NoteDuration.QUARTER, modelNote.getDuration().getDuration());
			assertEquals(cursorPosition[0], editor.getScoreCursor().getPosition(), 0.001);
			assertTrue(editor.getStaves().get(0).hasSelection());

			editor.redo();
			assertSame(staff1[0], editor.getStaves().get(1));
			assertEquals(NoteDuration.HALF, modelNote.getDuration().getDuration());
		});
	}

	@Test
	public void durationEditIsNoOpForMixedSelectionOrMismatchedChordVoices() throws Exception {
		final Note note = note(NoteDuration.QUARTER, 0f);
		final Rest rest = rest(NoteDuration.EIGHTH);
		final ScoreEditor editor = build(staff(note, rest));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			view.restoreSelection(2, 3);
			assertFalse(editor.areSelectedDurationsUniform());
			assertNull(editor.changeDurationOnSelection(NoteDuration.WHOLE));
			assertNull(editor.stepDurationOnSelection(1));
			assertEquals(NoteDuration.QUARTER, note.getDuration().getDuration());
			assertEquals(NoteDuration.EIGHTH, rest.getDuration().getDuration());
			assertFalse(editor.canUndo());
			assertFalse(editor.isDirty());
		});

		final Chord mixedChord = chord(NoteDuration.QUARTER, NoteDuration.EIGHTH);
		final ScoreEditor chordEditor = build(staff(mixedChord));
		SwingUtilities.invokeAndWait(() -> {
			chordEditor.getStaves().get(0).restoreSelection(2, 2);
			assertFalse(chordEditor.areSelectedDurationsUniform());
			assertNull(chordEditor.changeDurationOnSelection(NoteDuration.HALF));
			assertEquals(NoteDuration.QUARTER, mixedChord.getDuration().getDuration());
			assertEquals(NoteDuration.EIGHTH, mixedChord.getDuration2().getDuration());
			assertFalse(chordEditor.canUndo());
		});
	}

	@Test
	public void stepDurationChangesUniformSelectionAndClamps() throws Exception {
		final Note note = note(NoteDuration.QUARTER, 0f);
		final ScoreEditor editor = build(staff(note));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.stepDurationOnSelection(1));
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
			assertNotNull(editor.stepDurationOnSelection(1));
			assertEquals(NoteDuration.WHOLE, note.getDuration().getDuration());
			assertNull(editor.stepDurationOnSelection(1));
			assertNotNull(editor.stepDurationOnSelection(-1));
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
		});
	}

	@Test
	public void accidentalToggleAppliesToNotesChordsAndRespectsUniformity() throws Exception {
		final Note first = note(NoteDuration.QUARTER, 0f);
		final Note second = note(NoteDuration.QUARTER, 2f);
		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		final ScoreEditor editor = build(staff(first, second, chord));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			view.restoreSelection(2, 4);
			assertTrue(editor.areSelectedAccidentalsUniform());
			assertNotNull(editor.toggleAccidentalOnSelection(Accidental.SHARP));
			assertEquals(Accidental.SHARP, first.getAccidental(0));
			assertEquals(Accidental.SHARP, second.getAccidental(0));
			assertEquals(Accidental.SHARP, chord.getAccidental(0));
			assertEquals(Accidental.SHARP, chord.getAccidental(1));
			assertEquals(Accidental.SHARP, chord.getAccidental2(0));
			assertTrue(editor.isAccidentalOnSelection(Accidental.SHARP));

			editor.undo();
			assertNull(first.getAccidental(0));
			assertNull(second.getAccidental(0));
			assertNull(chord.getAccidental(0));
			assertNull(chord.getAccidental(1));
			assertNull(chord.getAccidental2(0));

			editor.redo();
			assertEquals(Accidental.SHARP, chord.getAccidental2(0));

			// Same accidental on a uniform selection toggles it off.
			assertNotNull(editor.toggleAccidentalOnSelection(Accidental.SHARP));
			assertNull(first.getAccidental(0));
			assertNull(chord.getAccidental2(0));
		});
	}

	@Test
	public void accidentalReplacementPreservesCourtesyAndRemovalClearsIt() throws Exception {
		final Note note = note(NoteDuration.QUARTER, 0f);
		note.setAccidental(0, Accidental.SHARP);
		note.setCourtesyAccidental(0, true);
		final ScoreEditor editor = build(staff(note));
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleAccidentalOnSelection(Accidental.FLAT));
			assertEquals(Accidental.FLAT, note.getAccidental(0));
			assertTrue(note.isCourtesyAccidental(0));
			assertNotNull(editor.toggleAccidentalOnSelection(Accidental.FLAT));
			assertNull(note.getAccidental(0));
			assertFalse(note.isCourtesyAccidental(0));
		});
	}

	@Test
	public void accidentalEditIsNoOpForMixedAccidentalsOrRestsOnly() throws Exception {
		final Note sharp = note(NoteDuration.QUARTER, 0f);
		sharp.setAccidental(0, Accidental.SHARP);
		final Note natural = note(NoteDuration.QUARTER, 1f);
		natural.setAccidental(0, Accidental.NATURAL);
		final ScoreEditor mixedEditor = build(staff(sharp, natural));
		SwingUtilities.invokeAndWait(() -> {
			mixedEditor.getStaves().get(0).restoreSelection(2, 3);
			assertFalse(mixedEditor.areSelectedAccidentalsUniform());
			assertNull(mixedEditor.toggleAccidentalOnSelection(Accidental.FLAT));
			assertEquals(Accidental.SHARP, sharp.getAccidental(0));
			assertEquals(Accidental.NATURAL, natural.getAccidental(0));
			assertFalse(mixedEditor.canUndo());
			assertFalse(mixedEditor.isDirty());
		});

		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		chord.setAccidental(0, Accidental.NATURAL);
		final ScoreEditor chordEditor = build(staff(chord));
		SwingUtilities.invokeAndWait(() -> {
			chordEditor.getStaves().get(0).restoreSelection(2, 2);
			assertFalse(chordEditor.areSelectedAccidentalsUniform());
			assertNull(chordEditor.toggleAccidentalOnSelection(Accidental.FLAT));
			assertEquals(Accidental.NATURAL, chord.getAccidental(0));
			assertNull(chord.getAccidental(1));
			assertFalse(chordEditor.canUndo());
		});

		final Rest rest = rest(NoteDuration.QUARTER);
		final ScoreEditor restEditor = build(staff(rest));
		SwingUtilities.invokeAndWait(() -> {
			restEditor.getStaves().get(0).restoreSelection(2, 2);
			assertFalse(restEditor.areSelectedAccidentalsUniform());
			assertNull(restEditor.toggleAccidentalOnSelection(Accidental.SHARP));
			assertFalse(restEditor.canUndo());
		});
	}

	@Test
	public void accidentalEditUpdatesExistingViewInPlaceAndMatchesRebuild() throws Exception {
		final Note note = note(NoteDuration.QUARTER, 0f);
		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		final Score score = new Score("test");
		final Staff modelStaff = staff(note, chord);
		score.addStaff(modelStaff);
		final ScoreEditor editor = build(score);
		final StaffEditor[] staffRef = new StaffEditor[1];
		final PositionedMusicalElement[] noteViewRef = new PositionedMusicalElement[1];
		final PositionedMusicalElement[] chordViewRef = new PositionedMusicalElement[1];
		final List<NoteHeadItem>[] noteHeadsRef = new List[1];
		final List<NoteHeadItem>[] chordHeadsRef = new List[1];
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staffRef[0] = staff;
			noteViewRef[0] = (PositionedMusicalElement) staff.findViewElement(note);
			chordViewRef[0] = (PositionedMusicalElement) staff.findViewElement(chord);
			noteHeadsRef[0] = noteViewRef[0].getNoteHeads();
			chordHeadsRef[0] = chordViewRef[0].getNoteHeads();
			staff.restoreSelection(2, 3);
			assertNotNull(editor.toggleAccidentalOnSelection(Accidental.SHARP));
			assertSame(staff, editor.getStaves().get(0));
			assertSame(noteViewRef[0], staff.findViewElement(note));
			assertSame(chordViewRef[0], staff.findViewElement(chord));
			assertEquals(noteHeadsRef[0], noteViewRef[0].getNoteHeads());
			assertTrue(noteHeadsRef[0].get(0).hasAccidental());
			assertTrue(chordHeadsRef[0].get(0).hasAccidental());
			assertTrue(chordHeadsRef[0].get(1).hasAccidental());
			assertTrue(chordHeadsRef[0].get(2).hasAccidental());
		});
		editor.awaitLayout();

		final ScoreEditor rebuilt = build(score);
		SwingUtilities.invokeAndWait(() -> {
			assertEquals(snapshot(editor, note), snapshot(rebuilt, note));
			assertEquals(snapshot(editor, chord), snapshot(rebuilt, chord));
			assertSame(staffRef[0], editor.getStaves().get(0));
			assertEquals(noteHeadsRef[0], noteViewRef[0].getNoteHeads());
			assertEquals(chordHeadsRef[0], chordViewRef[0].getNoteHeads());

			editor.getStaves().get(0).restoreSelection(2, 3);
			editor.toggleAccidentalOnSelection(Accidental.SHARP);
			assertNull(note.getAccidental(0));
			assertNull(chord.getAccidental(0));
			assertNull(chord.getAccidental2(0));
			assertFalse(noteHeadsRef[0].get(0).hasAccidental());
			assertFalse(chordHeadsRef[0].get(2).hasAccidental());
		});
	}

	private static String snapshot(final ScoreEditor editor, final SoundingElement modelElement) {
		final StaffEditor staff = editor.getStaves().get(0);
		final PositionedMusicalElement view = (PositionedMusicalElement) staff.findViewElement(modelElement);
		final double zoom = editor.getZoom();
		view.getPreferredWidth(false, zoom);
		final StringBuilder result = new StringBuilder();
		result.append(view.getPosition()).append('|').append(view.getLeftOverhang(false, zoom));
		for (final NoteHeadItem head : view.getNoteHeads()) {
			result.append('|').append(head.hasAccidental()).append(',').append(head.getPositionX()).append(',')
					.append(head.getAccidentalOffset()).append(',').append(head.getAccidentalWidth(zoom));
		}
		return result.toString();
	}

	@Test
	public void modelReplaceAccidentalPreservesListShapesAndClearsCourtesy() {
		final Note note = note(NoteDuration.QUARTER, 0f);
		assertEquals(0, note.getAccidentalsCount());
		note.replaceAccidental(0, Accidental.SHARP);
		assertEquals(1, note.getAccidentalsCount());
		assertEquals(Accidental.SHARP, note.getAccidental(0));
		note.replaceCourtesyAccidental(0, true);
		assertTrue(note.isCourtesyAccidental(0));
		note.replaceAccidental(0, Accidental.FLAT);
		assertEquals(1, note.getAccidentalsCount());
		assertEquals(Accidental.FLAT, note.getAccidental(0));
		assertTrue(note.isCourtesyAccidental(0));
		note.replaceAccidental(0, null);
		assertEquals(1, note.getAccidentalsCount());
		assertNull(note.getAccidental(0));
		assertFalse(note.isCourtesyAccidental(0));

		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		chord.replaceAccidental(0, Accidental.NATURAL);
		chord.replaceAccidental(1, Accidental.SHARP);
		assertEquals(2, chord.getAccidentalsCount());
		chord.replaceAccidental(0, Accidental.FLAT);
		assertEquals(2, chord.getAccidentalsCount());
		assertEquals(Accidental.FLAT, chord.getAccidental(0));
		assertEquals(Accidental.SHARP, chord.getAccidental(1));
		chord.replaceAccidental2(0, Accidental.SHARP);
		chord.replaceCourtesyAccidental2(0, true);
		chord.replaceAccidental2(0, null);
		assertEquals(1, chord.getAccidentals2Count());
		assertNull(chord.getAccidental2(0));
		assertFalse(chord.isCourtesyAccidental2(0));
	}

	private static ScoreEditor build(final Staff staff) throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff);
		return build(score);
	}

	private static ScoreEditor build(final Score score) throws Exception {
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
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, position);
		return note;
	}

	private static Rest rest(final NoteDuration duration) {
		final Rest rest = new Rest();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		rest.setDuration(modelDuration);
		rest.setPosition(0, 0f);
		return rest;
	}

	private static Chord chord(final NoteDuration duration, final NoteDuration duration2) {
		final Chord chord = new Chord();
		final Duration primary = new Duration();
		primary.setDuration(duration);
		chord.setDuration(primary);
		final Duration secondary = new Duration();
		secondary.setDuration(duration2);
		chord.setDuration2(secondary);
		chord.setPosition(0, 0f);
		chord.setPosition(1, 4f);
		chord.setPosition2(0, -2f);
		return chord;
	}

}
