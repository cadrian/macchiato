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

class EditElement extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final int modelIndex;
	private final VisibleElement oldElement;
	private final VisibleElement newElement;
	private final boolean insert;
	private final Runnable afterLayout;

	EditElement(final StaffEditor staff, final int modelIndex, final VisibleElement oldElement,
			final VisibleElement newElement, final boolean insert) {
		this(staff, modelIndex, oldElement, newElement, insert, null);
	}

	EditElement(final StaffEditor staff, final int modelIndex, final VisibleElement oldElement,
			final VisibleElement newElement, final boolean insert, final Runnable afterLayout) {
		this.staff = staff;
		this.modelIndex = modelIndex;
		this.oldElement = oldElement;
		this.newElement = newElement;
		this.insert = insert;
		this.afterLayout = afterLayout;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		final Staff model = staff.getModelStaff();
		if (insert) {
			model.removeElement(modelIndex);
		} else {
			model.getElements().set(modelIndex, oldElement);
		}
		staff.getScoreEditor().rebuild();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		final Staff model = staff.getModelStaff();
		if (insert) {
			model.insertElement(modelIndex, newElement);
		} else {
			model.getElements().set(modelIndex, newElement);
		}
		staff.getScoreEditor().rebuild(afterLayout);
	}

}
