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

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

class EditAddChord extends AbstractUndoableEdit {

	private static final long serialVersionUID = -86625680119623892L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final int pos;
	private final double position;
	private final NoteDuration duration;
	private final Accidental accidental;
	private final double zoom;

	EditAddChord(final StaffEditor staff, final Cursor cursor, final NoteDuration duration, final Accidental accidental,
			final double zoom) {
		this.staff = staff;
		this.cursor = cursor;
		pos = cursor.getPos();
		position = cursor.getPosition();
		this.duration = duration;
		this.accidental = accidental;
		this.zoom = zoom;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		// TODO Auto-generated method stub
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		// TODO Auto-generated method stub

	}

}
