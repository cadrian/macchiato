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

/**
 * Sets or clears the slur/tie flag of a list of sounding model elements.
 *
 * <p>The view tree is rebuilt after each mutation so the
 * {@code NoteEditorBuider} relinks the slur/tie arcs from the updated model
 * flags. The selection is restored by view index (flag changes do not move
 * elements), avoiding the position-based preservation used by {@code rebuild()}
 * which runs before the rebuilt layout has recomputed element positions.</p>
 */
class EditSlurTie extends AbstractUndoableEdit {

	private static final long serialVersionUID = -8738867426929425189L;

	private final ScoreEditor editor;
	private final List<SoundingElement> elements;
	private final boolean slur;
	private final boolean newValue;
	private final List<Boolean> oldValues = new ArrayList<>();
	private final int staffIndex;
	private int selectionFrom;
	private int selectionTo;

	EditSlurTie(final ScoreEditor editor, final StaffEditor staff, final List<SoundingElement> elements,
			final boolean slur, final boolean newValue) {
		this.editor = editor;
		this.elements = elements;
		this.slur = slur;
		this.newValue = newValue;
		staffIndex = editor.getStaves().indexOf(staff);
		selectionFrom = staff.getSelectionFrom();
		selectionTo = staff.getSelectionTo();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			set(elements.get(i), oldValues.get(i));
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
		oldValues.clear();
		for (final SoundingElement element : elements) {
			oldValues.add(get(element));
			set(element, newValue);
		}
		editor.rebuild();
		restoreSelection();
	}

	private void restoreSelection() {
		if (staffIndex < 0 || staffIndex >= editor.getStaves().size()) {
			return;
		}
		final StaffEditor rebuiltStaff = editor.getStaves().get(staffIndex);
		if (selectionFrom >= 0) {
			rebuiltStaff.restoreSelection(selectionFrom, selectionTo);
		}
	}

	private boolean get(final SoundingElement element) {
		return slur ? element.isSlur() : element.isTie();
	}

	private void set(final SoundingElement element, final boolean value) {
		if (slur) {
			element.setSlur(value);
		} else {
			element.setTie(value);
		}
	}

}
