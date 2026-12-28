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

import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;

class EditPageSetup extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final ScoreEditor editor;
	private final Score score;
	private final PageSetup oldSetup;
	private final PageSetup newSetup;
	private final boolean[] oldVisible;
	private final boolean[] newVisible;

	EditPageSetup(final ScoreEditor editor, final Score score, final PageSetup oldSetup, final PageSetup newSetup,
			final boolean[] oldVisible, final boolean[] newVisible) {
		this.editor = editor;
		this.score = score;
		this.oldSetup = oldSetup.copy();
		this.newSetup = newSetup.copy();
		this.oldVisible = oldVisible.clone();
		this.newVisible = newVisible.clone();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		apply(oldSetup, oldVisible);
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		apply(newSetup, newVisible);
	}

	void execute() {
		apply(newSetup, newVisible);
	}

	private void apply(final PageSetup setup, final boolean[] visible) {
		score.getProperties().getPageSetup().copyFrom(setup);
		for (int i = 0; i < score.getStaffCount() && i < visible.length; i++) {
			score.getStaff(i).getProperties().setVisible(visible[i]);
		}
		editor.applyPageSetupChange();
	}

}
