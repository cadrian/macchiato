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

import net.cadrian.macchiatogui.gui.editor.element.AbstractMusicalElement;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

class EditColor extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<VisibleElement> elements;
	private final List<String> oldColors = new ArrayList<>();
	private final String color;

	EditColor(final StaffEditor staff, final List<VisibleElement> elements, final String color) {
		this.staff = staff;
		this.elements = List.copyOf(elements);
		this.color = color;
		for (final VisibleElement element : elements) {
			oldColors.add(element.getColor());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			elements.get(i).setColor(oldColors.get(i));
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final VisibleElement element : elements) {
			element.setColor(color);
		}
		updateView();
	}

	private void updateView() {
		for (final VisibleElement element : elements) {
			final MusicalElement view = staff.findViewElement(element);
			if (view instanceof final AbstractMusicalElement musical) {
				musical.updateColor(element.getColor());
			}
		}
		staff.refresh(null);
	}

}
