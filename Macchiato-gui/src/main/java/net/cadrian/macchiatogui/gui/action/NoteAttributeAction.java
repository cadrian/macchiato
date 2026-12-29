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
import net.cadrian.macchiatogui.nwc.model.Articulation;

public class NoteAttributeAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final Articulation articulation;
	private final ToggleBinding toggle;

	public NoteAttributeAction(final Articulation articulation, final ActionMetadata metadata, final ToggleBinding toggle) {
		super(metadata);
		this.articulation = articulation;
		this.toggle = toggle == null ? new ToggleBinding(null, null) : toggle;
	}

	public void syncState() {
		if (toggle.hasSupplier()) {
			putValue(Action.SELECTED_KEY, toggle.isSelected());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (editor.hasSelection()) {
			editor.toggleArticulationOnSelection(articulation);
			syncState();
		} else if (toggle.canToggle()) {
			final boolean next = !toggle.isSelected();
			putValue(Action.SELECTED_KEY, next);
			toggle.setSelected(next);
		}
	}

}
