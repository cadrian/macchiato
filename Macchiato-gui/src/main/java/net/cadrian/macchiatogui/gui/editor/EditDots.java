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

class EditDots extends AbstractRebuildEdit {

	private static final long serialVersionUID = 1L;

	private final List<Duration> durations;
	private final List<Integer> oldDots = new ArrayList<>();
	private final int dots;

	EditDots(final ScoreEditor editor, final StaffEditor staff, final List<Duration> durations, final int dots) {
		super(editor, staff);
		this.durations = durations;
		this.dots = dots;
		for (final Duration duration : durations) {
			oldDots.add(duration.getDotted());
		}
	}

	@Override
	public void undo() throws CannotUndoException {
		super.undo();
		for (int i = 0; i < durations.size(); i++) {
			durations.get(i).setDotted(oldDots.get(i));
		}
		rebuild();
	}

	@Override
	public void redo() throws CannotRedoException {
		super.redo();
		execute();
	}

	void execute() {
		for (final Duration duration : durations) {
			duration.setDotted(dots);
		}
		rebuild();
	}

}
