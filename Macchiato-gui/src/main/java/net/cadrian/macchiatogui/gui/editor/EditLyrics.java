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

import net.cadrian.macchiatogui.nwc.model.Lyrics;

class EditLyrics extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final Lyrics oldLyrics;
	private final Lyrics newLyrics;

	EditLyrics(final StaffEditor staff, final Lyrics oldLyrics, final Lyrics newLyrics) {
		this.staff = staff;
		this.oldLyrics = oldLyrics.copy();
		this.newLyrics = newLyrics.copy();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		staff.getModelStaff().getLyrics().copyFrom(oldLyrics);
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		staff.getModelStaff().getLyrics().copyFrom(newLyrics);
		updateView();
	}

	private void updateView() {
		staff.rebuildLyrics();
		staff.refresh(null);
	}

}
