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
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;

import javax.swing.Action;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class NoteDotAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Mode {
		CYCLE, DOUBLE
	}

	private final Mode mode;
	private final ToggleBinding selection;
	private final IntBinding globalDots;

	public NoteDotAction(final Mode mode, final ActionMetadata metadata, final ToggleBinding selection,
			final IntBinding globalDots) {
		super(metadata);
		this.mode = mode;
		this.selection = selection == null ? new ToggleBinding(null, null) : selection;
		this.globalDots = globalDots == null ? new IntBinding(null, null) : globalDots;
	}

	public void syncState() {
		if (selection.hasSupplier()) {
			putValue(Action.SELECTED_KEY, selection.isSelected());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (editor.hasSelection()) {
			if (mode == Mode.CYCLE) {
				editor.cycleDotsOnSelection();
			} else {
				editor.toggleDotsOnSelection(2);
			}
			syncState();
		} else if (globalDots.canUpdate()) {
			final int current = globalDots.get();
			final int next;
			if (mode == Mode.CYCLE) {
				next = (current + 1) % 3;
			} else {
				next = current == 2 ? 0 : 2;
			}
			globalDots.set(next);
			syncState();
		}
	}

}
