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

import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;

/**
 * Adds/removes accidentals on all noteheads (including chord second voices) of
 * a uniform selection, restoring view selection across rebuild.
 */
class EditAccidentals extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;

	record Target(SoundingElement element, boolean secondary, int index) {

		Accidental accidental() {
			if (secondary && element instanceof final Chord chord) {
				return chord.getAccidental2(index);
			}
			return element.getAccidental(index);
		}

		boolean courtesy() {
			if (secondary && element instanceof final Chord chord) {
				return chord.isCourtesyAccidental2(index);
			}
			return element.isCourtesyAccidental(index);
		}

		void replaceAccidental(final Accidental accidental) {
			if (secondary && element instanceof final Chord chord) {
				chord.replaceAccidental2(index, accidental);
			} else {
				element.replaceAccidental(index, accidental);
			}
		}

		void replaceCourtesy(final boolean courtesy) {
			if (secondary && element instanceof final Chord chord) {
				chord.replaceCourtesyAccidental2(index, courtesy);
			} else {
				element.replaceCourtesyAccidental(index, courtesy);
			}
		}
	}

	private final List<Target> targets;
	private final List<Accidental> oldAccidentals = new ArrayList<>();
	private final List<Boolean> oldCourtesies = new ArrayList<>();
	private final Accidental accidental;
	private final boolean remove;

	static List<Target> targets(final List<SoundingElement> elements) {
		final List<Target> result = new ArrayList<>();
		for (final SoundingElement element : elements) {
			final int primaryCount = element.getPositionCount();
			for (int i = 0; i < primaryCount; i++) {
				result.add(new Target(element, false, i));
			}
			if (element instanceof final Chord chord) {
				final int secondaryCount = chord.getPosition2Count();
				for (int i = 0; i < secondaryCount; i++) {
					result.add(new Target(element, true, i));
				}
			}
		}
		return result;
	}

	EditAccidentals(final ScoreEditor editor, final StaffEditor staff, final List<Target> targets,
			final Accidental accidental, final boolean remove) {
		super(editor, staff);
		this.targets = List.copyOf(targets);
		this.accidental = accidental;
		this.remove = remove;
		for (final Target target : targets) {
			oldAccidentals.add(target.accidental());
			oldCourtesies.add(target.courtesy());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < targets.size(); i++) {
			final Target target = targets.get(i);
			target.replaceAccidental(oldAccidentals.get(i));
			target.replaceCourtesy(oldCourtesies.get(i));
		}
		rebuild();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final Target target : targets) {
			target.replaceAccidental(remove ? null : accidental);
		}
		rebuild();
	}

}
