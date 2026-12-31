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

import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

/**
 * Inserts a note whose slur/tie flag is armed (the global toolbar mode). Unlike
 * {@link EditAddNote}, this edit mutates the model and rebuilds the view tree
 * so the slur/tie arcs are relinked by {@link NoteEditorBuider}.
 */
class EditAddArticulatedNote extends AbstractRebuildEdit {

	private static final long serialVersionUID = 3054585844629385083L;

	private final StaffEditor staff;
	private final Cursor cursor;
	private final int pos;
	private final double position;
	private final NoteDuration duration;
	private final Accidental accidental;
	private final boolean courtesy;
	private final boolean slur;
	private final boolean tie;
	private final StemDirection stemDirection;
	private final int dots;
	private final List<Articulation> articulations;
	private final HairPin hairPin;
	private final int staffIndex;

	private Staff modelStaff;
	private Note modelNote;
	private int modelIndex;

	EditAddArticulatedNote(final ScoreEditor editor, final StaffEditor staff, final Cursor cursor,
			final NoteDuration duration, final Accidental accidental, final boolean courtesy, final boolean slur,
			final boolean tie, final StemDirection stemDirection, final int dots,
			final List<Articulation> articulations, final HairPin hairPin) {
		super(editor);
		this.staff = staff;
		this.cursor = cursor;
		pos = cursor.getPos();
		position = cursor.getPosition();
		this.duration = duration;
		this.accidental = accidental;
		this.courtesy = courtesy;
		this.slur = slur;
		this.tie = tie;
		this.stemDirection = stemDirection;
		this.dots = dots;
		this.articulations = new ArrayList<>(articulations);
		this.hairPin = hairPin;
		staffIndex = editor.getStaves().indexOf(staff);
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		if (modelStaff != null && modelNote != null) {
			final int current = modelStaff.indexOf(modelNote);
			if (current >= 0) {
				modelStaff.removeElement(current);
			}
		}
		rebuild(this::repositionAfterUndo);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		modelStaff = staff.getModelStaff();
		if (modelStaff != null) {
			modelIndex = staff.modelInsertionIndexForViewIndex(staff.findInsertionIndex(position));
		}
		modelNote = new Note();
		modelNote.setColor(staff.getScoreEditor().getEntryItemColor());
		modelNote.setNoteheadShape(staff.getScoreEditor().getEntryNoteheadShape());
		modelNote.setPosition(0, pos);
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		modelDuration.setDotted(dots);
		modelNote.setDuration(modelDuration);
		modelNote.setAccidental(0, accidental);
		if (courtesy) {
			modelNote.setCourtesyAccidental(0, true);
		}
		modelNote.setSlur(slur);
		modelNote.setAllTies(tie);
		modelNote.setStemDirection(stemDirection);
		modelNote.setHairPin(hairPin);
		for (final Articulation articulation : articulations) {
			modelNote.addArticulation(articulation);
		}
		if (modelStaff != null) {
			modelStaff.insertElement(modelIndex, modelNote);
		}
		rebuild(this::repositionAfterInsert);
	}

	private void repositionAfterInsert() {
		final StaffEditor rebuilt = editor.getStaves().get(staffIndex);
		if (rebuilt == null) {
			return;
		}
		final Staff model = rebuilt.getModelStaff();
		if (model != null && modelIndex >= 0 && modelIndex < model.getElementsCount()) {
			final MusicalElement inserted = rebuilt.findViewElement(model.getElement(modelIndex));
			if (inserted != null) {
				cursor.setPosition(rebuilt, rebuilt.getNextPosition(inserted.getPosition()), editor.getZoom());
			}
		}
	}

	private void repositionAfterUndo() {
		final StaffEditor rebuilt = editor.getStaves().get(staffIndex);
		if (rebuilt != null) {
			cursor.setPosition(rebuilt, position, editor.getZoom());
		}
	}

}
