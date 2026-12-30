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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

/**
 * Slur / tie entry mode toggle.
 *
 * <p>When the active staff has a selection, the action applies (or removes) the
 * slur/tie on every selected sounding element instead of toggling the global
 * mode. Without a selection it toggles the global "next entered note is
 * slurred/tied" state, mirrored by the toolbar two-state button.</p>
 */
public class SlurTieAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private static final Logger LOGGER = LoggerFactory.getLogger(SlurTieAction.class);

	public enum Type {
		SLUR, TIE
	}

	private final Type type;
	private final ToggleBinding toggle;

	public SlurTieAction(final Type type, final ActionMetadata metadata, final ToggleBinding toggle) {
		super(metadata);
		this.type = type;
		this.toggle = toggle == null ? new ToggleBinding(null, null) : toggle;
	}

	public void syncState() {
		final ScoreEditor editor = getEditor();
		if (editor != null && editor.hasSelection()) {
			putValue(Action.SELECTED_KEY,
					type == Type.SLUR ? editor.isSlurOnSelection() : editor.isTieOnSelection());
		} else if (toggle.hasSupplier()) {
			putValue(Action.SELECTED_KEY, toggle.isSelected());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		LOGGER.info("slur/tie action type={} hasSelection={}", type, editor.hasSelection());
		if (editor.hasSelection()) {
			if (type == Type.SLUR) {
				editor.toggleSlurOnSelection();
			} else {
				editor.toggleTieOnSelection();
			}
			syncState();
		} else if (toggle.canToggle()) {
			final boolean next = !toggle.isSelected();
			putValue(Action.SELECTED_KEY, next);
			toggle.setSelected(next);
		}
	}

}
