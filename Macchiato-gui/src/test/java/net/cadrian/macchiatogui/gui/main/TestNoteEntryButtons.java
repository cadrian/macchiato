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
package net.cadrian.macchiatogui.gui.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.event.KeyEvent;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.DurationStepAction;
import net.cadrian.macchiatogui.gui.action.SelectAccidentalAction;
import net.cadrian.macchiatogui.gui.action.SelectCourtesyAction;
import net.cadrian.macchiatogui.gui.action.SelectNoteDurationAction;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestNoteEntryButtons {

	@Test
	public void durationControlsApplyToUniformSelectionAndPreserveInsertDefault() throws Exception {
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final ScoreEditor editor = build(staff(note(NoteDuration.QUARTER), rest(NoteDuration.QUARTER)), durationButtons,
				new NoteAccidentalButtons(new ApplicationContext()));
		final Note modelNote = (Note) editor.getScore().getStaff(0).getElement(1);
		final Rest modelRest = (Rest) editor.getScore().getStaff(0).getElement(2);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor;
			// no selection: action updates insertion default only
			final SelectNoteDurationAction eighth = new SelectNoteDurationAction(ActionId.NOTE_DURATION_EIGHTH,
					"Eighth", NoteDuration.EIGHTH, KeyEvent.VK_4, KeyEvent.VK_NUMPAD4);
			eighth.setEditor(ed);
			eighth.actionPerformed(null);
			assertEquals(NoteDuration.EIGHTH, durationButtons.getSelectedDuration());
			assertTrue(durationButtons.getButtons().get(NoteDuration.EIGHTH.ordinal()).isSelected());

			ed.getStaves().get(0).restoreSelection(2, 2);
			ed.refreshNoteEntryButtonState();
			assertTrue(durationButtons.getButtons().get(NoteDuration.QUARTER.ordinal()).isSelected());

			final SelectNoteDurationAction half = new SelectNoteDurationAction(ActionId.NOTE_DURATION_HALF, "Half",
					NoteDuration.HALF, KeyEvent.VK_2, KeyEvent.VK_NUMPAD2);
			half.setEditor(ed);
			half.actionPerformed(null);
			assertEquals(NoteDuration.HALF, modelNote.getDuration().getDuration());
			assertEquals("insertion default must be independent", NoteDuration.EIGHTH,
					durationButtons.getSelectedDuration());
			assertTrue(durationButtons.getButtons().get(NoteDuration.HALF.ordinal()).isSelected());

			// mixed selection: neutral buttons and no-op duration action
			ed.getStaves().get(0).restoreSelection(2, 3);
			ed.refreshNoteEntryButtonState();
			assertFalse(anyDurationSelected(durationButtons));
			final SelectNoteDurationAction whole = new SelectNoteDurationAction(ActionId.NOTE_DURATION_WHOLE, "Whole",
					NoteDuration.WHOLE, KeyEvent.VK_1, KeyEvent.VK_NUMPAD1);
			whole.setEditor(ed);
			whole.actionPerformed(null);
			assertEquals(NoteDuration.HALF, modelNote.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, modelRest.getDuration().getDuration());
			assertEquals(NoteDuration.EIGHTH, durationButtons.getSelectedDuration());

			ed.getStaves().get(0).clearSelection();
			ed.refreshNoteEntryButtonState();
			assertTrue(durationButtons.getButtons().get(NoteDuration.EIGHTH.ordinal()).isSelected());
			assertEquals(NoteDuration.EIGHTH, durationButtons.getSelectedDuration());
		});
	}

	@Test
	public void accidentalControlsApplyToUniformSelectionAndPreserveInsertDefault() throws Exception {
		final Note first = note(NoteDuration.QUARTER);
		final Note second = note(NoteDuration.QUARTER);
		final NoteAccidentalButtons accidentalButtons = new NoteAccidentalButtons(new ApplicationContext());
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final ScoreEditor editor = build(staff(first, second), durationButtons, accidentalButtons);
		SwingUtilities.invokeAndWait(() -> {
			final SelectAccidentalAction sharp = new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_SHARP, "Sharp",
					Accidental.SHARP, KeyEvent.VK_9, KeyEvent.VK_NUMPAD9);
			sharp.setEditor(editor);
			sharp.actionPerformed(null);
			assertEquals(Accidental.SHARP, accidentalButtons.getSelectedAccidental());
			assertTrue(accidentalButtons.getButtons().get(Accidental.SHARP.ordinal()).isSelected());

			final SelectAccidentalAction natural = new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_NATURAL,
					"Natural", Accidental.NATURAL, KeyEvent.VK_7, KeyEvent.VK_NUMPAD7);
			natural.setEditor(editor);
			// preserve an insertion default (flat) while editing a selection
			final SelectAccidentalAction flat = new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_FLAT, "Flat",
					Accidental.FLAT, KeyEvent.VK_8, KeyEvent.VK_NUMPAD8);
			flat.setEditor(editor);
			flat.actionPerformed(null);
			assertEquals(Accidental.FLAT, accidentalButtons.getSelectedAccidental());
			flat.actionPerformed(null);
			assertEquals(null, accidentalButtons.getSelectedAccidental());

			editor.getStaves().get(0).restoreSelection(2, 3);
			editor.refreshNoteEntryButtonState();
			assertFalse(anyAccidentalSelected(accidentalButtons));
			natural.actionPerformed(null);
			assertEquals(Accidental.NATURAL, first.getAccidental(0));
			assertEquals(Accidental.NATURAL, second.getAccidental(0));
			assertEquals("insertion default must be independent", null,
					accidentalButtons.getSelectedAccidental());
			assertTrue(accidentalButtons.getButtons().get(Accidental.NATURAL.ordinal()).isSelected());

			// repeated natural toggles it off
			natural.actionPerformed(null);
			assertEquals(null, first.getAccidental(0));
			assertEquals(null, second.getAccidental(0));

			editor.getStaves().get(0).clearSelection();
			editor.refreshNoteEntryButtonState();
			assertFalse(anyAccidentalSelected(accidentalButtons));
		});
	}

	@Test
	public void courtesyAccidentalTogglesSelectionAndInsertionState() throws Exception {
		final Note first = note(NoteDuration.QUARTER);
		final Note second = note(NoteDuration.QUARTER);
		final NoteAccidentalButtons accidentalButtons = new NoteAccidentalButtons(new ApplicationContext());
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final ScoreEditor editor = build(staff(first, second), durationButtons, accidentalButtons);
		SwingUtilities.invokeAndWait(() -> {
			final SelectCourtesyAction courtesy = new SelectCourtesyAction(ActionId.NOTE_ACCIDENTAL_COURTESY,
					"Courtesy Accidental");
			courtesy.setEditor(editor);
			courtesy.actionPerformed(null);
			assertTrue(accidentalButtons.isCourtesySelected());

			editor.getStaves().get(0).restoreSelection(2, 3);
			editor.refreshNoteEntryButtonState();
			courtesy.actionPerformed(null);
			assertEquals(Accidental.NATURAL, first.getAccidental(0));
			assertTrue(first.isCourtesyAccidental(0));
			assertEquals(Accidental.NATURAL, second.getAccidental(0));
			assertTrue(second.isCourtesyAccidental(0));

			courtesy.actionPerformed(null);
			assertEquals(Accidental.NATURAL, first.getAccidental(0));
			assertFalse(first.isCourtesyAccidental(0));
			assertEquals(Accidental.NATURAL, second.getAccidental(0));
			assertFalse(second.isCourtesyAccidental(0));

			// Insertion state remains independent from the selection edit.
			editor.getStaves().get(0).clearSelection();
			editor.refreshNoteEntryButtonState();
			assertTrue(accidentalButtons.isCourtesySelected());
		});
	}

	@Test
	public void mixedAccidentalSelectionIsNoOp() throws Exception {
		final Note sharp = note(NoteDuration.QUARTER);
		sharp.setAccidental(0, Accidental.SHARP);
		final Note natural = note(NoteDuration.QUARTER);
		natural.setAccidental(0, Accidental.NATURAL);
		final NoteAccidentalButtons accidentalButtons = new NoteAccidentalButtons(new ApplicationContext());
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final ScoreEditor editor = build(staff(sharp, natural), durationButtons, accidentalButtons);
		SwingUtilities.invokeAndWait(() -> {
			final SelectAccidentalAction flat = new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_FLAT, "Flat",
					Accidental.FLAT, KeyEvent.VK_8, KeyEvent.VK_NUMPAD8);
			flat.setEditor(editor);
			flat.actionPerformed(null); // set insertion default
			editor.getStaves().get(0).restoreSelection(2, 3);
			editor.refreshNoteEntryButtonState();
			assertFalse(anyAccidentalSelected(accidentalButtons));
			flat.actionPerformed(null);
			assertEquals(Accidental.SHARP, sharp.getAccidental(0));
			assertEquals(Accidental.NATURAL, natural.getAccidental(0));
			assertFalse(editor.isDirty());
			// no-op on a mixed selection leaves the insertion default intact
			flat.actionPerformed(null);
			assertEquals(Accidental.FLAT, accidentalButtons.getSelectedAccidental());
		});
	}

	@Test
	public void buttonClickHandlersReceiveDurationAndAccidental() throws Exception {
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final NoteAccidentalButtons accidentalButtons = new NoteAccidentalButtons(new ApplicationContext());
		final NoteDuration[] duration = new NoteDuration[1];
		final Accidental[] accidental = new Accidental[1];
		durationButtons.setSelectionHandler(value -> duration[0] = value);
		accidentalButtons.setSelectionHandler(value -> accidental[0] = value);
		SwingUtilities.invokeAndWait(() -> {
			durationButtons.getButtons().get(NoteDuration.HALF.ordinal()).doClick();
			accidentalButtons.getButtons().get(Accidental.SHARP.ordinal()).doClick();
		});
		assertEquals(NoteDuration.HALF, duration[0]);
		assertEquals(Accidental.SHARP, accidental[0]);
	}

	@Test
	public void durationStepActionsApplyToUniformSelectionAndInsertionDefault() throws Exception {
		final Note note = note(NoteDuration.QUARTER);
		final Rest rest = rest(NoteDuration.QUARTER);
		final Chord chord = chord(NoteDuration.QUARTER, NoteDuration.QUARTER);
		final NoteDurationButtons durationButtons = new NoteDurationButtons(new ApplicationContext());
		final ScoreEditor editor = build(staff(note, rest, chord), durationButtons,
				new NoteAccidentalButtons(new ApplicationContext()));
		SwingUtilities.invokeAndWait(() -> {
			final DurationStepAction augment = new DurationStepAction(DurationStepAction.Type.AUGMENT);
			final DurationStepAction diminish = new DurationStepAction(DurationStepAction.Type.DIMINISH);
			augment.setEditor(editor);
			diminish.setEditor(editor);

			// no selection: steps the insertion default
			augment.actionPerformed(null);
			assertEquals(NoteDuration.HALF, durationButtons.getSelectedDuration());
			assertTrue(durationButtons.getButtons().get(NoteDuration.HALF.ordinal()).isSelected());
			diminish.actionPerformed(null);
			assertEquals(NoteDuration.QUARTER, durationButtons.getSelectedDuration());

			// uniform selection: augment/diminish all selected notes, rests and both chord voices
			editor.getStaves().get(0).restoreSelection(2, 4);
			augment.actionPerformed(null);
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, rest.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, chord.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, chord.getDuration2().getDuration());
			assertEquals(NoteDuration.QUARTER, durationButtons.getSelectedDuration());
			diminish.actionPerformed(null);
			assertEquals(NoteDuration.QUARTER, note.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, rest.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, chord.getDuration().getDuration());
			assertEquals(NoteDuration.QUARTER, chord.getDuration2().getDuration());

			// mixed selection: no-op
			editor.getStaves().get(0).restoreSelection(2, 2);
			augment.actionPerformed(null);
			editor.getStaves().get(0).restoreSelection(2, 3);
			diminish.actionPerformed(null);
			assertEquals(NoteDuration.QUARTER, rest.getDuration().getDuration());
			assertEquals(NoteDuration.HALF, note.getDuration().getDuration());
			editor.getStaves().get(0).restoreSelection(3, 3);
			diminish.actionPerformed(null);
			assertEquals(NoteDuration.EIGHTH, rest.getDuration().getDuration());

			// clamping at whole/64th
			editor.getStaves().get(0).clearSelection();
			durationButtons.select(NoteDuration.WHOLE);
			augment.actionPerformed(null);
			assertEquals(NoteDuration.WHOLE, durationButtons.getSelectedDuration());
			durationButtons.select(NoteDuration.SIXTY_FOURTH);
			diminish.actionPerformed(null);
			assertEquals(NoteDuration.SIXTY_FOURTH, durationButtons.getSelectedDuration());
		});
	}

	private static boolean anyDurationSelected(final NoteDurationButtons buttons) {
		for (int i = 0; i < buttons.getButtons().size(); i++) {
			if (buttons.getButtons().get(i).isSelected()) {
				return true;
			}
		}
		return false;
	}

	private static boolean anyAccidentalSelected(final NoteAccidentalButtons buttons) {
		for (int i = 0; i < buttons.getButtons().size(); i++) {
			if (buttons.getButtons().get(i).isSelected()) {
				return true;
			}
		}
		return false;
	}

	private static ScoreEditor build(final Staff staff) throws Exception {
		return build(staff, new NoteDurationButtons(new ApplicationContext()),
				new NoteAccidentalButtons(new ApplicationContext()));
	}

	private static ScoreEditor build(final Staff staff, final NoteDurationButtons durationButtons,
			final NoteAccidentalButtons accidentalButtons) throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff);
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				durationButtons, accidentalButtons));
		holder[0].awaitLayout();
		return holder[0];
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

	private static Staff staff(final VisibleElement... elements) {
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		for (final VisibleElement element : elements) {
			staff.addElement(element);
		}
		return staff;
	}

	private static Note note(final NoteDuration duration) {
		final Note note = new Note();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, 0f);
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

}
