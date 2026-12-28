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

class EditZoom extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final ScoreEditor editor;
	private final int oldLevel;
	private final int newLevel;

	EditZoom(final ScoreEditor editor, final int oldLevel, final int newLevel) {
		this.editor = editor;
		this.oldLevel = oldLevel;
		this.newLevel = newLevel;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		editor.applyZoomLevel(oldLevel);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		apply();
	}

	void execute() {
		apply();
	}

	private void apply() {
		editor.applyZoomLevel(newLevel);
	}

}
