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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.event.ActionEvent;
import java.lang.reflect.Constructor;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.InsertRestAction;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.main.NoteDurationButtons;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestRestEntry {

	@Test
	public void enterRestUsesSelectedDurationAndMovesCursorAfterWithUndoRedo() throws Exception {
		final ApplicationContext context = new ApplicationContext();
		try {
			final NoteDurationButtons durationButtons = durationButtons(context, NoteDuration.HALF);
			final Clef clef = new Clef();
			final Note note = note(NoteDuration.QUARTER);
			final Score score = new Score("test");
			final Staff modelStaff = new Staff();
			modelStaff.addElement(clef);
			modelStaff.addElement(note);
			score.addStaff(modelStaff);
			final ScoreEditor editor = build(score, context, durationButtons);
			final StaffEditor[] staffHolder = new StaffEditor[1];
			final int[] beforeElementsHolder = new int[1];
			final double[] beforeCursorHolder = new double[1];
			final Rest[] modelRestHolder = new Rest[1];
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				staffHolder[0] = staff;
				final MusicalElement clefView = staff.findViewElement(clef);
				final double insertPosition = staff.getNextPosition(clefView.getPosition());
				editor.getScoreCursor().setPosition(staff, insertPosition, editor.getZoom());
				beforeCursorHolder[0] = editor.getScoreCursor().getPosition();
				beforeElementsHolder[0] = modelStaff.getElementsCount();

				context.getToolBarActions().setDots(1);
				final UndoableEdit edit = editor.enterRest();
				assertNotNull(edit);
				assertEquals(beforeElementsHolder[0] + 1, modelStaff.getElementsCount());
				final Rest modelRest = findNewRest(modelStaff, beforeElementsHolder[0]);
				assertNotNull(modelRest);
				modelRestHolder[0] = modelRest;
				assertEquals(NoteDuration.HALF, modelRest.getDuration().getDuration());
				assertEquals(1, modelRest.getDuration().getDotted());
				final PositionedMusicalElement restView = (PositionedMusicalElement) staff
						.findViewElement(modelRest);
				assertNotNull(restView);
				assertTrue(restView.isRest());
			});
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = staffHolder[0];
				final PositionedMusicalElement restView = (PositionedMusicalElement) staff
						.findViewElement(modelRestHolder[0]);
				assertTrue("cursor must move past the inserted rest",
						editor.getScoreCursor().getPosition() > restView.getPosition());

				editor.undo();
				assertEquals(beforeElementsHolder[0], modelStaff.getElementsCount());
				assertNull(staff.findViewElement(modelRestHolder[0]));
			});
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> assertEquals(beforeCursorHolder[0],
					editor.getScoreCursor().getPosition(), 0.01));
			SwingUtilities.invokeAndWait(editor::redo);
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				assertEquals(beforeElementsHolder[0] + 1, modelStaff.getElementsCount());
				final MusicalElement restView = staffHolder[0]
						.findViewElement(findNewRest(modelStaff, beforeElementsHolder[0]));
				assertNotNull(restView);
				assertTrue(editor.getScoreCursor().getPosition() > restView.getPosition());
			});
		} finally {
			context.getMidiPortManager().shutdown();
		}
	}

	@Test
	public void spaceRestActionEntersRestDirectlyWithToolbarDuration() throws Exception {
		final ApplicationContext context = new ApplicationContext();
		try {
			final NoteDurationButtons durationButtons = durationButtons(context, NoteDuration.EIGHTH);
			final Score score = new Score("test");
			final Staff modelStaff = new Staff();
			modelStaff.addElement(new Clef());
			modelStaff.addElement(note(NoteDuration.QUARTER));
			score.addStaff(modelStaff);
			final ScoreEditor editor = build(score, context, durationButtons);
			final Rest[] modelRestHolder = new Rest[1];
			SwingUtilities.invokeAndWait(() -> {
				final int before = modelStaff.getElementsCount();
				final InsertRestAction action = new InsertRestAction();
				assertEquals(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_SPACE, 0),
						action.getValue(javax.swing.Action.ACCELERATOR_KEY));
				action.setEditor(editor);
				action.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "rest"));
				assertEquals(before + 1, modelStaff.getElementsCount());
				final Rest modelRest = findNewRest(modelStaff, before);
				assertNotNull(modelRest);
				modelRestHolder[0] = modelRest;
				assertEquals(NoteDuration.EIGHTH, modelRest.getDuration().getDuration());
			});
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				final PositionedMusicalElement restView = (PositionedMusicalElement) staff
						.findViewElement(modelRestHolder[0]);
				assertNotNull(restView);
				assertTrue(editor.getScoreCursor().getPosition() > restView.getPosition());
			});
		} finally {
			context.getMidiPortManager().shutdown();
		}
	}

	private static Rest findNewRest(final Staff modelStaff, final int oldCount) {
		for (int i = 0; i < modelStaff.getElementsCount(); i++) {
			if (modelStaff.getElement(i) instanceof final Rest rest) {
				return rest;
			}
		}
		return null;
	}

	private static NoteDurationButtons durationButtons(final ApplicationContext context, final NoteDuration duration)
			throws Exception {
		final Constructor<NoteDurationButtons> ctor = NoteDurationButtons.class
				.getDeclaredConstructor(ApplicationContext.class);
		ctor.setAccessible(true);
		final NoteDurationButtons buttons = ctor.newInstance(context);
		buttons.select(duration);
		return buttons;
	}

	private static ScoreEditor build(final Score score, final ApplicationContext context,
			final NoteDurationButtons durationButtons) throws Exception {
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, context, null, durationButtons, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Note note(final NoteDuration duration) {
		final Note note = new Note();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, 0f);
		return note;
	}

}
