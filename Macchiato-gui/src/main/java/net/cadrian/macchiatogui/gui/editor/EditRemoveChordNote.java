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
	private final Cursor cursor;
	private final double zoom;
	private final PositionedMusicalElement chord;
	private final MusicalElement successor;
	private final NoteHeadItem noteHead;
	private final int index;

	EditRemoveChordNote(final StaffEditor staff, final Cursor cursor, final double zoom,
			final PositionedMusicalElement chord, final MusicalElement successor, final NoteHeadItem noteHead,
			final int index) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.chord = chord;
		this.successor = successor;
		this.noteHead = noteHead;
		this.index = index;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		chord.insertItem(index, noteHead);
		reposition();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		chord.removeItem(noteHead);
		reposition();
	}

	private void reposition() {
		staff.refresh(() -> {
			if (successor != null) {
				cursor.setPosition(staff, successor.getPosition(), zoom);
			}
		});
	}

}