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

import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Adds a notehead to a chord while the slur/tie entry-mode arm is active.
 *
 * <p>Because the slur/tie arcs are relinked from the model by
 * {@link NoteEditorBuider}, this edit mutates the model and rebuilds the view
 * tree, like {@link EditAddArticulatedNote}. The tie arm applies only to the
 * newly added notehead; the slur arm is chord-level and slurs the whole
 * chord.</p>
 */
class EditAddArticulatedChordNote extends AbstractRebuildEdit {

	private static final long serialVersionUID = 549710143029430964L;

	private static final Logger LOGGER = LoggerFactory.getLogger(EditAddArticulatedChordNote.class);

	private final Cursor cursor;
	private final double zoom;
	private final Staff modelStaff;
	private final int modelIndex;
	private final Chord modelChord;
	private final VisibleElement originalModelElement;
	private final int pos;
	private final Accidental accidental;
	private final boolean courtesy;
	private final boolean slur;
	private final boolean tie;
	private final int staffIndex;
	private final double successorPosition;
	private final String entryColor;
	private final net.cadrian.macchiatogui.nwc.model.NoteheadShape entryShape;

	private boolean oldSlur;
	private int modelNoteIndex;

	EditAddArticulatedChordNote(final ScoreEditor editor, final StaffEditor staff, final Cursor cursor, final double zoom,
			final Staff modelStaff, final int modelIndex, final VisibleElement modelElement, final int pos,
			final Accidental accidental, final boolean courtesy, final boolean slur, final boolean tie,
			final MusicalElement successor) {
		super(editor);
		this.cursor = cursor;
		this.zoom = zoom;
		this.modelStaff = modelStaff;
		this.modelIndex = modelIndex;
		this.pos = pos;
		this.accidental = accidental;
		this.courtesy = courtesy;
		this.slur = slur;
		this.tie = tie;
		staffIndex = editor.getStaves().indexOf(staff);
		successorPosition = successor != null ? successor.getPosition() : -1;
		entryColor = staff.getScoreEditor().getEntryItemColor();
		entryShape = staff.getScoreEditor().getEntryNoteheadShape();

		if (modelElement instanceof final Chord chord) {
			modelChord = chord;
			originalModelElement = null;
		} else {
			final Note note = (Note) modelElement;
			modelChord = new Chord(note);
			originalModelElement = note;
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		modelChord.removeFirstNote(modelNoteIndex);
		modelChord.setSlur(oldSlur);
		if (originalModelElement != null) {
			modelStaff.removeElement(modelIndex);
			modelStaff.insertElement(modelIndex, originalModelElement);
		}
		rebuild(this::repositionAfterUndo);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		LOGGER.info("articulated chord add: staffIndex={} modelIndex={} original={} chord={} positions={}", staffIndex,
				modelIndex, originalModelElement == null ? "chord" : "note", modelChord, modelChord.getPositionCount());
		if (originalModelElement != null) {
			modelStaff.removeElement(modelIndex);
			modelStaff.insertElement(modelIndex, modelChord);
		}
		oldSlur = modelChord.isSlur();
		modelNoteIndex = modelChord.getPositionCount();
		modelChord.setColor(entryColor);
		modelChord.setNoteheadShape(entryShape);
		modelChord.addFirstNote((float) pos, accidental);
		if (courtesy) {
			modelChord.replaceCourtesyAccidental(modelNoteIndex, true);
		}
		modelChord.replaceTie(modelNoteIndex, tie);
		if (slur) {
			modelChord.setSlur(true);
		}
		LOGGER.info("articulated chord add done: positions={} slur={} tie[{}]={}", modelChord.getPositionCount(),
				modelChord.isSlur(), modelNoteIndex, modelChord.isTie(modelNoteIndex));
		rebuild(this::repositionAfterUndo);
	}

	private void repositionAfterUndo() {
		if (successorPosition < 0 || staffIndex < 0 || staffIndex >= editor.getStaves().size()) {
			return;
		}
		cursor.setPosition(editor.getStaves().get(staffIndex), successorPosition, zoom);
	}

}
