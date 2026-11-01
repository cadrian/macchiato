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

import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;

/**
 * Removes a notehead from an existing chord (Ctrl+Backspace).
 */
class EditRemoveChordNote extends AbstractUndoableEdit {

	private static final long serialVersionUID = -2157680814259248916L;

	private final StaffEditor staff;
	private final PositionedMusicalElement chord;
	private final NoteHeadItem noteHead;
	private final int index;

	EditRemoveChordNote(final StaffEditor staff, final PositionedMusicalElement chord, final NoteHeadItem noteHead,
			final int index) {
		this.staff = staff;
		this.chord = chord;
		this.noteHead = noteHead;
		this.index = index;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		chord.insertItem(index, noteHead);
		staff.refresh(null);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		chord.removeItem(noteHead);
		staff.refresh(null);
	}

}