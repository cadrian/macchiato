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

/**
 * Sets or clears the slur/tie flag of a list of sounding model elements.
 *
 * <p>The existing view elements are kept and their slur/tie arcs are relinked
 * in place from the updated model flags. For ties, every notehead (including
 * chord members) is affected, and the full per-notehead state is snapshotted
 * so partial ties survive undo.</p>
 */
class EditSlurTie extends AbstractUndoableEdit {

	private static final long serialVersionUID = -8738867426929425189L;

	private record State(boolean slur, boolean legacyTie, boolean[] primaryTies, boolean[] secondaryTies) {
	}

	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final boolean slur;
	private final boolean newValue;
	private final List<State> oldStates = new ArrayList<>();

	EditSlurTie(final StaffEditor staff, final List<SoundingElement> elements, final boolean slur,
			final boolean newValue) {
		this.staff = staff;
		this.elements = elements;
		this.slur = slur;
		this.newValue = newValue;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			restore(elements.get(i), oldStates.get(i));
		}
		updateView();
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
			apply(element, newValue);
		}
		updateView();
	}

	private void updateView() {
		staff.rebuildSlurTies();
		staff.refresh(null);
	}

	private State capture(final SoundingElement element) {
		final boolean[] primaryTies = new boolean[element.getPositionCount()];
		for (int i = 0; i < primaryTies.length; i++) {
			primaryTies[i] = element.isTie(i);
		}
		final boolean[] secondaryTies;
		if (element instanceof final Chord chord) {
			secondaryTies = new boolean[chord.getPosition2Count()];
			for (int i = 0; i < secondaryTies.length; i++) {
				secondaryTies[i] = chord.isTie2(i);
			}
		} else {
			secondaryTies = null;
		}
		return new State(element.isSlur(), element.isTie(), primaryTies, secondaryTies);
	}

	private void restore(final SoundingElement element, final State state) {
		element.setSlur(state.slur());
		element.setTie(state.legacyTie());
		for (int i = 0; i < state.primaryTies().length; i++) {
			element.replaceTie(i, state.primaryTies()[i]);
		}
		if (state.secondaryTies() != null && element instanceof final Chord chord) {
			for (int i = 0; i < state.secondaryTies().length; i++) {
				chord.replaceTie2(i, state.secondaryTies()[i]);
			}
		}
	}

	private void apply(final SoundingElement element, final boolean value) {
		if (slur) {
			element.setSlur(value);
		} else {
			element.setAllTies(value);
		}
	}

}
