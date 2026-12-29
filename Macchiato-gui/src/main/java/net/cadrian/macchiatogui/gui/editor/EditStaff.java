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

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

class EditStaff extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	enum Mode {
		ADD, REMOVE, MOVE
	}

	private final ScoreEditor editor;
	private final Mode mode;
	private final Staff staff;
	private final int index;
	private final int newIndex;
	private final int previousFocus;
	private final int executeFocus;

	EditStaff(final ScoreEditor editor, final Mode mode, final Staff staff, final int index, final int newIndex,
			final int previousFocus) {
		this.editor = editor;
		this.mode = mode;
		this.staff = staff;
		this.index = index;
		this.newIndex = newIndex;
		this.previousFocus = previousFocus;
		switch (mode) {
		case ADD:
			executeFocus = index;
			break;
		case REMOVE:
			final int remaining = editor.getScore().getStaffCount() - 1;
			executeFocus = Math.max(0, Math.min(index, remaining - 1));
			break;
		case MOVE:
			executeFocus = newIndex;
			break;
		default:
			throw new IllegalStateException("unexpected staff edit mode");
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		final Score score = editor.getScore();
		switch (mode) {
		case ADD:
			score.removeStaff(index);
			editor.rebuild();
			editor.focusStaffIndex(Math.max(0, Math.min(previousFocus, score.getStaffCount() - 1)));
			break;
		case REMOVE:
			score.insertStaff(index, staff);
			editor.rebuild();
			editor.focusStaffIndex(Math.min(index, score.getStaffCount() - 1));
			break;
		case MOVE:
			score.moveStaff(newIndex, index);
			editor.rebuild();
			editor.focusStaffIndex(index);
			break;
		default:
			throw new IllegalStateException("unexpected staff edit mode");
		}
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		final Score score = editor.getScore();
		switch (mode) {
		case ADD:
			score.insertStaff(index, staff);
			break;
		case REMOVE:
			score.removeStaff(index);
			break;
		case MOVE:
			score.moveStaff(index, newIndex);
			break;
		default:
			throw new IllegalStateException("unexpected staff edit mode");
		}
		editor.rebuild();
		editor.focusStaffIndex(executeFocus);
	}

}
