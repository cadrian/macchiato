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

class EditRemoveElement extends AbstractUndoableEdit {

	private static final long serialVersionUID = -8102912458231779191L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final double zoom;
	private final MusicalElement element;
	private final int index;

	EditRemoveElement(final StaffEditor staff, final Cursor cursor, final double zoom, final MusicalElement element,
			final int index) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.element = element;
		this.index = index;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		staff.undoRemoveElementAt(element, index);
		staff.refresh(() -> cursor.setPosition(staff, element.getPosition(), zoom));
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		staff.removeElementAt(element, index);
		staff.refresh(() -> cursor.setPosition(staff, element.getPosition(), zoom));
	}

}