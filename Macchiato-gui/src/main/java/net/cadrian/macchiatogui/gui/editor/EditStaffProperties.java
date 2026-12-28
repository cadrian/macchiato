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

import net.cadrian.macchiatogui.nwc.model.StaffSettings;

class EditStaffProperties extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final StaffSettings oldSettings;
	private final StaffSettings newSettings;

	EditStaffProperties(final StaffEditor staff, final StaffSettings oldSettings, final StaffSettings newSettings) {
		this.staff = staff;
		this.oldSettings = oldSettings;
		this.newSettings = newSettings;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		oldSettings.applyTo(staff.getModelStaff());
		staff.getScoreEditor().rebuild();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		newSettings.applyTo(staff.getModelStaff());
		staff.getScoreEditor().rebuild();
	}

}
