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
import java.util.Arrays;
import java.util.List;

import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;

/**
 * Per-notehead tie edit for a selection.
 *
 * <p>Unlike the older whole-element slur/tie toggle, this edit stores the
 * desired tie state for every notehead (primary and second-stem chord members)
 * so multiple-selection matching and partial chords survive undo.</p>
 */
class EditTieSelection extends AbstractUndoableEdit {

	private static final long serialVersionUID = 5047975082267409649L;

	private static final Logger LOGGER = LoggerFactory.getLogger(EditTieSelection.class);

	record Target(boolean[] primary, boolean[] secondary) {
	}

	private record State(boolean[] primary, boolean[] secondary) {
	}

	private final ScoreEditor editor;
	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final List<Target> targets;
	private final List<State> oldStates = new ArrayList<>();
	private final int staffIndex;
	private int selectionFrom;
	private int selectionTo;

	EditTieSelection(final ScoreEditor editor, final StaffEditor staff, final List<SoundingElement> elements,
			final List<Target> targets) {
		this.editor = editor;
		this.staff = staff;
		this.elements = elements;
		this.targets = targets;
		staffIndex = editor.getStaves().indexOf(staff);
		selectionFrom = staff.getSelectionFrom();
		selectionTo = staff.getSelectionTo();
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			restore(elements.get(i), oldStates.get(i));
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
		oldStates.clear();
		for (final SoundingElement element : elements) {
			oldStates.add(capture(element));
		}
		for (int i = 0; i < elements.size(); i++) {
			final State old = oldStates.get(i);
			final Target target = targets.get(i);
			LOGGER.info("tie edit {} old={}/{} new={}/{}", i, Arrays.toString(old.primary()),
					old.secondary() == null ? "-" : Arrays.toString(old.secondary()), Arrays.toString(target.primary()),
					target.secondary() == null ? "-" : Arrays.toString(target.secondary()));
			apply(elements.get(i), target);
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

	private State capture(final SoundingElement element) {
		final boolean[] primary = new boolean[element.getPositionCount()];
		for (int i = 0; i < primary.length; i++) {
			primary[i] = element.isTie(i);
		}
		final boolean[] secondary;
		if (element instanceof final Chord chord) {
			secondary = new boolean[chord.getPosition2Count()];
			for (int i = 0; i < secondary.length; i++) {
				secondary[i] = chord.isTie2(i);
			}
		} else {
			secondary = null;
		}
		return new State(primary, secondary);
	}

	private void restore(final SoundingElement element, final State state) {
		for (int i = 0; i < state.primary().length; i++) {
			element.replaceTie(i, state.primary()[i]);
		}
		if (state.secondary() != null && element instanceof final Chord chord) {
			for (int i = 0; i < state.secondary().length; i++) {
				chord.replaceTie2(i, state.secondary()[i]);
			}
		}
	}

	private void apply(final SoundingElement element, final Target target) {
		for (int i = 0; i < target.primary().length; i++) {
			element.replaceTie(i, target.primary()[i]);
		}
		if (target.secondary() != null && element instanceof final Chord chord) {
			for (int i = 0; i < target.secondary().length; i++) {
				chord.replaceTie2(i, target.secondary()[i]);
			}
		}
	}

}
