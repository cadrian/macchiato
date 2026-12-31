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
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Adds a notehead to an existing chord (Ctrl+Enter).
 */
class EditAddChordNote extends AbstractUndoableEdit {

	private static final long serialVersionUID = -8073492266008520566L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final double zoom;
	private final PositionedMusicalElement chord;
	private final MusicalElement successor;
	private final NoteHeadItem noteHead;
	private final boolean courtesy;
	private Staff modelStaff;
	private Chord modelChord;
	private int modelNoteIndex;

	EditAddChordNote(final StaffEditor staff, final Cursor cursor, final double zoom, final PositionedMusicalElement chord,
			final MusicalElement successor, final NoteHeadItem noteHead, final boolean courtesy) {
		this.staff = staff;
		this.cursor = cursor;
		this.zoom = zoom;
		this.chord = chord;
		this.successor = successor;
		this.noteHead = noteHead;
		this.courtesy = courtesy;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		chord.removeItem(noteHead);
		if (modelChord != null) {
			modelChord.removeFirstNote(modelNoteIndex);
		}
		reposition();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		modelStaff = staff.getModelStaff();
		if (modelStaff != null) {
			final int modelIndex = staff.getModelStaff() == null ? -1
					: staff.getModelStaff().indexOf(chord.getModelElement());
			if (modelIndex >= 0 && modelIndex < modelStaff.getElementsCount()
					&& modelStaff.getElement(modelIndex) instanceof final Chord chordModel) {
				modelChord = chordModel;
				modelChord.setColor(staff.getScoreEditor().getEntryItemColor());
				modelChord.setNoteheadShape(staff.getScoreEditor().getEntryNoteheadShape());
				chord.updateColor(modelChord.getColor());
				for (final NoteHeadItem head : chord.getNoteHeads()) {
					head.updateNoteheadShape(modelChord.getNoteheadShape());
				}
				modelNoteIndex = modelChord.getPositionCount();
				modelChord.addFirstNote((float) noteHead.getPositionY(), noteHead.getAccidental());
				if (courtesy) {
					modelChord.replaceCourtesyAccidental(modelNoteIndex, true);
				}
			}
		}
		chord.addItem(noteHead);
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