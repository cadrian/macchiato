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

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

class EditMoveSelection extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final ScoreEditor editor;
	private final StaffEditor staff;
	private final List<VisibleElement> elements;
	private final int delta;
	private final List<float[]> oldPositions = new ArrayList<>();
	private final List<float[]> oldSecondaryPositions = new ArrayList<>();
	private final int staffIndex;
	private final int selectionFrom;
	private final int selectionTo;
	private boolean captured;

	EditMoveSelection(final ScoreEditor editor, final StaffEditor staff, final List<VisibleElement> elements,
			final int delta) {
		this.editor = editor;
		this.staff = staff;
		this.elements = elements;
		this.delta = delta;
		staffIndex = editor.getStaves().indexOf(staff);
		selectionFrom = staff.getSelectionFrom();
		selectionTo = staff.getSelectionTo();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			apply(elements.get(i), oldPositions.get(i), oldSecondaryPositions.get(i));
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
		if (!captured) {
			capture();
			captured = true;
		}
		for (int i = 0; i < elements.size(); i++) {
			final float[] primary = oldPositions.get(i);
			final float[] secondary = oldSecondaryPositions.get(i);
			final float[] shiftedPrimary;
			if (primary.length == 0) {
				shiftedPrimary = new float[] { delta };
			} else {
				shiftedPrimary = new float[primary.length];
				for (int p = 0; p < primary.length; p++) {
					shiftedPrimary[p] = primary[p] + delta;
				}
			}
			final float[] shiftedSecondary = secondary == null ? null : new float[secondary.length];
			if (shiftedSecondary != null) {
				for (int p = 0; p < secondary.length; p++) {
					shiftedSecondary[p] = secondary[p] + delta;
				}
			}
			apply(elements.get(i), shiftedPrimary, shiftedSecondary);
		}
		editor.rebuild();
		restoreSelection();
	}

	private void capture() {
		oldPositions.clear();
		oldSecondaryPositions.clear();
		for (final VisibleElement element : elements) {
			final float[] primary = new float[element.getPositionCount()];
			for (int p = 0; p < primary.length; p++) {
				primary[p] = element.getPosition(p);
			}
			oldPositions.add(primary);
			if (element instanceof final Chord chord) {
				final float[] secondary = new float[chord.getPosition2Count()];
				for (int p = 0; p < secondary.length; p++) {
					secondary[p] = chord.getPosition2(p);
				}
				oldSecondaryPositions.add(secondary);
			} else {
				oldSecondaryPositions.add(null);
			}
		}
	}

	private void apply(final VisibleElement element, final float[] primary, final float[] secondary) {
		if (primary.length == 0) {
			element.clearPositions();
		} else {
			for (int p = 0; p < primary.length; p++) {
				element.setPosition(p, primary[p]);
			}
		}
		if (secondary != null && element instanceof final Chord chord) {
			for (int p = 0; p < secondary.length; p++) {
				chord.setPosition2(p, secondary[p]);
			}
		}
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
