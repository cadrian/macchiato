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

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

/**
 * Changes the note value of a uniform selection of duration objects, preserving
 * dots and tuplet metadata and restoring the view selection across rebuild.
 */
class EditDuration extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;

	private final List<Duration> durations;
	private final List<NoteDuration> oldDurations = new ArrayList<>();
	private final NoteDuration newDuration;

	EditDuration(final ScoreEditor editor, final StaffEditor staff, final List<Duration> durations,
			final NoteDuration newDuration) {
		super(editor, staff);
		this.durations = List.copyOf(durations);
		this.newDuration = newDuration;
		for (final Duration duration : durations) {
			oldDurations.add(duration.getDuration());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < durations.size(); i++) {
			durations.get(i).setDuration(oldDurations.get(i));
		}
		rebuildStaff();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final Duration duration : durations) {
			duration.setDuration(newDuration);
		}
		rebuildStaff();
	}

}
