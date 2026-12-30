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

import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Staff;

class EditAddNote extends AbstractUndoableEdit {

	private static final long serialVersionUID = -86625680119623892L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final int pos;
	private final double position;
	private final NoteDuration duration;
	private final Accidental accidental;
	private final boolean courtesy;
	private final double zoom;

	private volatile PositionedMusicalElement newNote;
	private Note modelNote;
	private int modelIndex;
	private Staff modelStaff;

	EditAddNote(final StaffEditor staff, final Cursor cursor, final NoteDuration duration, final Accidental accidental,
			final boolean courtesy, final double zoom) {
		this.staff = staff;
		this.cursor = cursor;
		pos = cursor.getPos();
		position = cursor.getPosition();
		this.duration = duration;
		this.accidental = accidental;
		this.courtesy = courtesy;
		this.zoom = zoom;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		final double position = newNote.getPosition();
		staff.undoInsertNewNote(newNote);
		modelStaff.removeElement(modelStaff.indexOf(modelNote));
		newNote = null;
		staff.refresh(() -> {
			cursor.setPosition(staff, position, zoom);
		});
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		modelStaff = staff.getModelStaff();
		if (modelStaff != null) {
			final int viewIndex = staff.findInsertionIndex(position);
			modelIndex = Math.max(0, Math.min(viewIndex - 1, modelStaff.getElementsCount()));
		}
		newNote = staff.insertNewNote(pos, position, duration, accidental, courtesy);
		modelNote = new Note();
		final String color = staff.getScoreEditor().getEntryItemColor();
		modelNote.setColor(color);
		modelNote.setNoteheadShape(staff.getScoreEditor().getEntryNoteheadShape());
		newNote.setModelElement(modelNote);
		if (newNote != null) {
			newNote.updateColor(color);
		}
		modelNote.setPosition(0, pos);
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		modelNote.setDuration(modelDuration);
		modelNote.setAccidental(0, accidental);
		if (courtesy) {
			modelNote.setCourtesyAccidental(0, true);
		}
		if (modelStaff != null) {
			modelStaff.insertElement(modelIndex, modelNote);
		}
		staff.refresh(() -> {
			// TODO focus the right staff
			cursor.setPosition(staff, staff.getNextPosition(newNote.getPosition()), zoom);
		});
	}

}
