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

import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;

class EditNotehead extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final List<NoteheadShape> oldShapes = new ArrayList<>();
	private final NoteheadShape shape;

	EditNotehead(final StaffEditor staff, final List<SoundingElement> elements, final NoteheadShape shape) {
		this.staff = staff;
		this.elements = List.copyOf(elements);
		this.shape = shape == null ? NoteheadShape.STANDARD : shape;
		for (final SoundingElement element : elements) {
			oldShapes.add(element.getNoteheadShape());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			elements.get(i).setNoteheadShape(oldShapes.get(i));
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final SoundingElement element : elements) {
			element.setNoteheadShape(shape);
		}
		updateView();
	}

	private void updateView() {
		for (final SoundingElement element : elements) {
			final MusicalElement view = staff.findViewElement(element);
			if (view instanceof final PositionedMusicalElement positioned) {
				for (final NoteHeadItem head : positioned.getNoteHeads()) {
					head.updateNoteheadShape(element.getNoteheadShape());
				}
				positioned.invalidateLayout();
			}
		}
		staff.refresh(null);
	}

}
