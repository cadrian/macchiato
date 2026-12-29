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
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

/**
 * Augments or diminishes the selected durations (or the next-entry duration when
 * there is no selection).
 */
public class DurationStepAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Type {
		AUGMENT(ActionId.NOTE_DURATION_AUGMENT, "Augment Duration", 1),
		DIMINISH(ActionId.NOTE_DURATION_DIMINISH, "Diminish Duration", -1);

		private final String id;
		private final String name;
		private final int direction;

		Type(final String id, final String name, final int direction) {
			this.id = id;
			this.name = name;
			this.direction = direction;
		}
	}

	private final Type type;

	public DurationStepAction(final Type type) {
		super(type.id, type.name);
		this.type = type;
		if (type == Type.AUGMENT) {
			withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK));
			withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, 0));
		} else {
			withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, 0));
			withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0));
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.stepSelectedDuration(type.direction);
	}

}
