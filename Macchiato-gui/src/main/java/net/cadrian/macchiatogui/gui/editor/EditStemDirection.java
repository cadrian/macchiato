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

import java.util.ArrayList;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

class EditStemDirection extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final ScoreEditor editor;
	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final StemDirection direction;
	private final List<StemDirection> oldDirections = new ArrayList<>();
	private final int staffIndex;
	private final int selectionFrom;
	private final int selectionTo;

	EditStemDirection(final ScoreEditor editor, final StaffEditor staff, final List<SoundingElement> elements,
			final StemDirection direction) {
		this.editor = editor;
		this.staff = staff;
		this.elements = elements;
		this.direction = direction;
		staffIndex = editor.getStaves().indexOf(staff);
		selectionFrom = staff.getSelectionFrom();
		selectionTo = staff.getSelectionTo();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			elements.get(i).setStemDirection(oldDirections.get(i));
		}
		editor.rebuild();
		restoreSelection();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		oldDirections.clear();
		for (final SoundingElement element : elements) {
			oldDirections.add(element.getStemDirection());
			element.setStemDirection(direction);
		}
		editor.rebuild();
		restoreSelection();
	}

	private void restoreSelection() {
		if (staffIndex < 0 || staffIndex >= editor.getStaves().size()) {
			return;
		}
		final StaffEditor rebuilt = editor.getStaves().get(staffIndex);
		if (selectionFrom >= 0) {
			rebuilt.restoreSelection(selectionFrom, selectionTo);
		}
	}

}
