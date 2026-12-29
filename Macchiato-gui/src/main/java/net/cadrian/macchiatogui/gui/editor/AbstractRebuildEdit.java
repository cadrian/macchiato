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

/**
 * Base class for edits that intentionally mutate the model and rebuild the
 * view tree through {@link ScoreEditor#rebuild()}. When constructed with a
 * source staff, the staff's selection is restored after each rebuild.
 */
abstract class AbstractRebuildEdit extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	protected final ScoreEditor editor;
	private final int staffIndex;
	private final int selectionFrom;
	private final int selectionTo;

	AbstractRebuildEdit(final ScoreEditor editor) {
		this.editor = editor;
		staffIndex = -1;
		selectionFrom = -1;
		selectionTo = -1;
	}

	AbstractRebuildEdit(final ScoreEditor editor, final StaffEditor staff) {
		this.editor = editor;
		staffIndex = editor.getStaves().indexOf(staff);
		selectionFrom = staff.getSelectionFrom();
		selectionTo = staff.getSelectionTo();
	}

	protected final void rebuild() {
		editor.rebuild();
		restoreSelection();
	}

	protected final void rebuild(final Runnable afterLayout) {
		editor.rebuild(afterLayout);
		restoreSelection();
	}

	protected final void rebuildStaff() {
		if (staffIndex >= 0 && staffIndex < editor.getStaves().size()) {
			editor.rebuildStaff(staffIndex);
		} else {
			editor.rebuild();
		}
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
