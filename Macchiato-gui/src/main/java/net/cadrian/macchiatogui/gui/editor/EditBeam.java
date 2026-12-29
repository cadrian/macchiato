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

import java.util.List;

import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

class EditBeam extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;

	private final List<BeamEditPlanner.Change> changes;

	EditBeam(final ScoreEditor editor, final StaffEditor staff, final List<BeamEditPlanner.Change> changes) {
		super(editor, staff);
		this.changes = List.copyOf(changes);
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (final BeamEditPlanner.Change change : changes) {
			change.element().setBeamPosition(change.oldBeam());
		}
		rebuildStaff();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final BeamEditPlanner.Change change : changes) {
			change.element().setBeamPosition(change.newBeam());
		}
		rebuildStaff();
	}

}
