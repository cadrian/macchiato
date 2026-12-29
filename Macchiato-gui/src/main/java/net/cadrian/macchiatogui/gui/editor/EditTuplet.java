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

class EditTuplet extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;

	private final List<TupletEditPlanner.Change> changes;

	EditTuplet(final ScoreEditor editor, final StaffEditor staff, final List<TupletEditPlanner.Change> changes) {
		super(editor, staff);
		this.changes = List.copyOf(changes);
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (final TupletEditPlanner.Change change : changes) {
			change.duration().setTupletDivisor(change.oldDivisor());
			change.duration().setTupletTime(change.oldTime());
			change.duration().setTupletPosition(change.oldPosition());
		}
		rebuildStaff();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final TupletEditPlanner.Change change : changes) {
			change.duration().setTupletDivisor(change.newDivisor());
			change.duration().setTupletTime(change.newTime());
			change.duration().setTupletPosition(change.newPosition());
		}
		rebuildStaff();
	}

}
