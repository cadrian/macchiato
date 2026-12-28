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
import net.cadrian.macchiatogui.nwc.model.SustainPedal;

class EditSustainPedal extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final int modelIndex;
	private final SustainPedal oldPedal;
	private final SustainPedal newPedal;
	private final boolean insert;

	EditSustainPedal(final StaffEditor staff, final int modelIndex, final SustainPedal pedal) {
		this(staff, modelIndex, null, pedal, true);
	}

	EditSustainPedal(final StaffEditor staff, final int modelIndex, final SustainPedal oldPedal,
			final SustainPedal newPedal, final boolean insert) {
		this.staff = staff;
		this.modelIndex = modelIndex;
		this.oldPedal = oldPedal;
		this.newPedal = newPedal;
		this.insert = insert;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		final Staff model = staff.getModelStaff();
		if (insert) {
			model.removeElement(modelIndex);
		} else {
			model.getElements().set(modelIndex, oldPedal);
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
			model.insertElement(modelIndex, newPedal);
		} else {
			model.getElements().set(modelIndex, newPedal);
		}
		staff.getScoreEditor().rebuild();
	}

}