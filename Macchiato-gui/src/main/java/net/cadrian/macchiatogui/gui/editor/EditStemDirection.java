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
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

class EditStemDirection extends AbstractUndoableEdit {

	private static final long serialVersionUID = 1L;

	private final StaffEditor staff;
	private final List<SoundingElement> elements;
	private final List<RestChord> restChords;
	private final StemDirection direction;
	private final List<StemDirection> oldDirections = new ArrayList<>();
	private final List<StemDirection> oldRestDirections = new ArrayList<>();

	EditStemDirection(final StaffEditor staff, final List<SoundingElement> elements, final StemDirection direction) {
		this(staff, elements, List.of(), direction);
	}

	EditStemDirection(final StaffEditor staff, final List<SoundingElement> elements, final List<RestChord> restChords,
			final StemDirection direction) {
		this.staff = staff;
		this.elements = elements;
		this.restChords = restChords;
		this.direction = direction;
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < elements.size(); i++) {
			elements.get(i).setStemDirection(oldDirections.get(i));
		}
		for (int i = 0; i < restChords.size(); i++) {
			restChords.get(i).getChord().setStemDirection(oldRestDirections.get(i));
		}
		updateView();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		oldDirections.clear();
		oldRestDirections.clear();
		for (final SoundingElement element : elements) {
			oldDirections.add(element.getStemDirection());
			element.setStemDirection(direction);
		}
		for (final RestChord restChord : restChords) {
			oldRestDirections.add(restChord.getChord().getStemDirection());
			restChord.getChord().setStemDirection(direction);
		}
		updateView();
	}

	private void updateView() {
		for (final SoundingElement element : elements) {
			final MusicalElement view = staff.findViewElement(element);
			if (view instanceof final PositionedMusicalElement positioned) {
				positioned.updateStemDirection(element.getStemDirection());
			}
		}
		for (final RestChord restChord : restChords) {
			final MusicalElement view = staff.findViewElement(restChord);
			if (view instanceof final RestChordElement restChordElement) {
				restChordElement.updateStemDirection(restChord.getChord().getStemDirection());
			}
		}
		staff.refresh(null);
	}

}
