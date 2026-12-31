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

import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

class EditRemoveElement extends AbstractUndoableEdit {

	private static final long serialVersionUID = -8102912458231779191L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final double zoom;
	private final MusicalElement element;
	private final int index;
	private Staff modelStaff;
	private VisibleElement modelElement;
	private int modelIndex;
	private final MusicalElement successor;

	EditRemoveElement(final StaffEditor staff, final Cursor cursor, final double zoom, final MusicalElement element,
			final int index, final MusicalElement successor) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.element = element;
		this.index = index;
		this.successor = successor;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		staff.undoRemoveElementAt(element, index);
		if (modelStaff != null && modelElement != null) {
			modelStaff.insertElement(modelIndex, modelElement);
		}
		staff.refresh(this::repositionCursor);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		modelStaff = staff.getModelStaff();
		if (modelStaff != null) {
			modelElement = element.getModelElement();
			modelIndex = modelElement == null ? -1 : modelStaff.indexOf(modelElement);
			if (modelIndex >= 0) {
				modelStaff.removeElement(modelIndex);
			}
		}
		staff.removeElementAt(element, index);
		staff.refresh(this::repositionCursor);
	}

	/**
	 * Move the cursor to the element that was immediately to the right of the
	 * removed one (or the new last element when nothing is left to its right).
	 * Using the successor's reference — rather than the removed element's stale
	 * position — keeps the cursor where the caret belongs even when the removal
	 * does not shift ticks (a timeless barline/time signature).
	 */
	private void repositionCursor() {
		final MusicalElement target = successor != null ? successor
				: staff.getElementsCount() > 0 ? staff.getElement(staff.getElementsCount() - 1) : null;
		if (target != null) {
			cursor.setPosition(staff, target.getPosition(), zoom);
		}
	}

}