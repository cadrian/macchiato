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
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Direct rest entry at the cursor (Space), analogous to {@link EditAddNote}:
 * inserts a rest with the selected duration/dots, advances the cursor past it,
 * and undoes/redoes model and view incrementally.
 */
class EditAddRest extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final double position;
	private final NoteDuration duration;
	private final int dots;
	private final double zoom;

	private PositionedMusicalElement newRest;
	private Rest modelRest;
	private int modelIndex;
	private Staff modelStaff;

	EditAddRest(final StaffEditor staff, final Cursor cursor, final NoteDuration duration, final int dots,
			final double zoom) {
		this.staff = staff;
		this.cursor = cursor;
		position = cursor.getPosition();
		this.duration = duration;
		this.dots = dots;
		this.zoom = zoom;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		final double restPosition = newRest.getPosition();
		staff.undoInsertNewElement(newRest);
		if (modelStaff != null) {
			final int index = modelStaff.indexOf(modelRest);
			if (index >= 0) {
				modelStaff.removeElement(index);
			}
		}
		newRest = null;
		staff.refresh(() -> cursor.setPosition(staff, restPosition, zoom));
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
		modelRest = new Rest();
		modelRest.setColor(staff.getScoreEditor().getEntryItemColor());
		modelRest.setPosition(0, 0f);
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		modelDuration.setDotted(dots);
		modelRest.setDuration(modelDuration);
		newRest = staff.insertNewRest(modelRest, position);
		if (modelStaff != null) {
			modelStaff.insertElement(modelIndex, modelRest);
		}
		staff.refresh(() -> cursor.setPosition(staff, staff.getNextPosition(newRest.getPosition()), zoom));
	}

}
