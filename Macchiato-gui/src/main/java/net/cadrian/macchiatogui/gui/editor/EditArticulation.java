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

import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;

class EditArticulation extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final Articulation articulation;
	private final boolean add;
	private final List<Boolean> oldStates = new ArrayList<>();

	EditArticulation(final StaffEditor staff, final List<SoundingElement> elements, final Articulation articulation,
			final boolean add) {
		this.staff = staff;
		this.elements = elements;
		this.articulation = articulation;
		this.add = add;
		for (final SoundingElement element : elements) {
			oldStates.add(element.isArticulation(articulation));
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			final SoundingElement element = elements.get(i);
			element.removeArticulation(articulation);
			if (oldStates.get(i)) {
				element.addArticulation(articulation);
			}
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final SoundingElement element : elements) {
			element.removeArticulation(articulation);
			if (add) {
				element.addArticulation(articulation);
			}
		}
		updateView();
	}

	private void updateView() {
		for (final SoundingElement element : elements) {
			final MusicalElement view = staff.findViewElement(element);
			if (view instanceof final PositionedMusicalElement positioned) {
				positioned.setArticulations(element.getArticulations());
			}
		}
		staff.refresh(null);
	}

}
