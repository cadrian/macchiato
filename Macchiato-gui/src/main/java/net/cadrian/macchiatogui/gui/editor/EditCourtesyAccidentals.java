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

import net.cadrian.macchiatogui.nwc.model.Accidental;

/**
 * Toggles courtesy accidentals on all noteheads of a selection. With no
 * accidental, toggling creates a parenthesized natural; toggling an existing
 * courtesy keeps the accidental and removes its parentheses.
 */
class EditCourtesyAccidentals extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<EditAccidentals.Target> targets;
	private final List<EditAccidentals.ViewTarget> viewTargets;
	private final List<Accidental> oldAccidentals = new ArrayList<>();
	private final List<Boolean> oldCourtesies = new ArrayList<>();

	EditCourtesyAccidentals(final StaffEditor staff, final List<EditAccidentals.Target> targets) {
		this.staff = staff;
		this.targets = List.copyOf(targets);
		this.viewTargets = EditAccidentals.resolveViewTargets(staff, targets);
		for (final EditAccidentals.Target target : targets) {
			oldAccidentals.add(target.accidental());
			oldCourtesies.add(target.courtesy());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < targets.size(); i++) {
			final EditAccidentals.Target target = targets.get(i);
			target.replaceAccidental(oldAccidentals.get(i));
			target.replaceCourtesy(oldCourtesies.get(i));
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final EditAccidentals.Target target : targets) {
			final Accidental current = target.accidental();
			if (current == null) {
				target.replaceAccidental(Accidental.NATURAL);
				target.replaceCourtesy(true);
			} else {
				target.replaceCourtesy(!target.courtesy());
			}
		}
		updateView();
	}

	private void updateView() {
		for (final EditAccidentals.ViewTarget viewTarget : viewTargets) {
			final EditAccidentals.Target target = viewTarget.target();
			viewTarget.head().updateAccidental(target.accidental(), target.courtesy());
			viewTarget.view().invalidateLayout();
		}
		staff.refresh(null);
	}

}
