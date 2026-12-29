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
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;
import net.cadrian.macchiatogui.gui.action.StaffEditAction;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestStaffEditing {

	@Test
	public void appendStaffAtBottomFocusesItAndUndoes() throws Exception {
		final Settings settings = build(2);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.setFocusedStaff(editor.getStaves().get(0));
			assertEquals(2, editor.getScore().getStaffCount());
			final UndoableEdit edit = editor.appendStaff();
			assertNotNull(edit);
			assertEquals(3, editor.getScore().getStaffCount());
			assertEquals(3, editor.getStaves().size());
			assertTrue(editor.getStaves().get(2).isFocused());
			assertEquals(0, editor.getScore().getStaff(2).getElementsCount());
			edit.undo();
			assertEquals(2, editor.getScore().getStaffCount());
			assertTrue(editor.getStaves().get(0).isFocused());
			edit.redo();
			assertEquals(3, editor.getScore().getStaffCount());
			assertTrue(editor.getStaves().get(2).isFocused());
		});
	}

	@Test
	public void removeFocusedStaffFocusesNeighborAndUndoes() throws Exception {
		final Settings settings = build(3);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.setFocusedStaff(editor.getStaves().get(1)); // focus staff 1
			final UndoableEdit edit = editor.removeFocusedStaff();
			assertNotNull(edit);
			assertEquals(2, editor.getScore().getStaffCount());
			assertEquals("C", editor.getScore().getStaff(1).getName());
			assertTrue(editor.getStaves().get(1).isFocused());
			edit.undo();
			assertEquals(3, editor.getScore().getStaffCount());
			assertEquals("B", editor.getScore().getStaff(1).getName());
			assertTrue(editor.getStaves().get(1).isFocused());
		});
	}

	@Test
	public void lastStaffCannotBeRemoved() throws Exception {
		final Settings settings = build(1);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			assertFalse(editor.canDeleteStaff());
			assertNull(editor.removeFocusedStaff());
			assertEquals(1, editor.getScore().getStaffCount());
		});
	}

	@Test
	public void moveStaffUpAndDownWithUndo() throws Exception {
		final Settings settings = build(3);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			editor.setFocusedStaff(editor.getStaves().get(1)); // B
			final UndoableEdit down = editor.moveFocusedStaff(1);
			assertNotNull(down);
			assertEquals(List.of("A", "C", "B"), names(editor));
			assertTrue(editor.getStaves().get(2).isFocused());
			down.undo();
			assertEquals(List.of("A", "B", "C"), names(editor));
			assertTrue(editor.getStaves().get(1).isFocused());
			down.redo();
			assertEquals(List.of("A", "C", "B"), names(editor));
			final UndoableEdit up = editor.moveFocusedStaff(-1);
			assertNotNull(up);
			assertEquals(List.of("A", "B", "C"), names(editor));
			assertTrue(editor.getStaves().get(1).isFocused());
			editor.previousStaff();
			assertNull(editor.moveFocusedStaff(-1));
		});
	}

	@Test
	public void staffActionsFollowFocusAndBoundaries() throws Exception {
		final Settings settings = build(1);
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = settings.editor();
			final ActionRegistry registry = settings.context().getActionRegistry();
			registry.setActiveEditor(editor);
			final StaffEditAction add = (StaffEditAction) registry.get(ActionId.STAFF_ADD);
			final StaffEditAction delete = (StaffEditAction) registry.get(ActionId.STAFF_DELETE);
			final StaffEditAction up = (StaffEditAction) registry.get(ActionId.STAFF_MOVE_UP);
			final StaffEditAction down = (StaffEditAction) registry.get(ActionId.STAFF_MOVE_DOWN);
			assertTrue(add.isEnabled());
			assertFalse(delete.isEnabled());
			assertFalse(up.isEnabled());
			assertFalse(down.isEnabled());
			editor.appendStaff();
			// focus is on the new bottom staff
			assertTrue(delete.isEnabled());
			assertTrue(up.isEnabled());
			assertFalse(down.isEnabled());
		});
	}

	private static List<String> names(final ScoreEditor editor) {
		final List<String> result = new ArrayList<>();
		for (int i = 0; i < editor.getScore().getStaffCount(); i++) {
			result.add(editor.getScore().getStaff(i).getName());
		}
		return result;
	}

	private record Settings(ScoreEditor editor, ApplicationContext context) {
	}

	private static Settings build(final int staffCount) throws Exception {
		final ApplicationContext context = new ApplicationContext();
		final Score score = new Score("test");
		for (int i = 0; i < staffCount; i++) {
			final Staff staff = new Staff();
			staff.setName(Character.toString((char) ('A' + i)));
			score.addStaff(staff);
		}
		final Settings[] result = new Settings[1];
		SwingUtilities.invokeAndWait(() -> {
			result[0] = new Settings(new ScoreEditor("test", score, context, null, null, null), context);
		});
		result[0].editor().awaitLayout();
		return result[0];
	}

}
