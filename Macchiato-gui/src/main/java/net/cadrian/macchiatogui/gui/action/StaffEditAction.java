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

public class StaffEditAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Operation {
		ADD(ActionId.STAFF_ADD, "Add Staff", KeyEvent.VK_A, KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK),
		DELETE(ActionId.STAFF_DELETE, "Delete Staff", KeyEvent.VK_D, KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK),
		MOVE_UP(ActionId.STAFF_MOVE_UP, "Move Staff Up", KeyEvent.VK_U, KeyEvent.VK_PAGE_UP,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
		MOVE_DOWN(ActionId.STAFF_MOVE_DOWN, "Move Staff Down", KeyEvent.VK_O, KeyEvent.VK_PAGE_DOWN,
				InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);

		private final String id;
		private final String name;
		private final int mnemonic;
		private final int keyCode;
		private final int modifiers;

		Operation(final String id, final String name, final int mnemonic, final int keyCode, final int modifiers) {
			this.id = id;
			this.name = name;
			this.mnemonic = mnemonic;
			this.keyCode = keyCode;
			this.modifiers = modifiers;
		}
	}

	private final Operation operation;

	public StaffEditAction(final Operation operation) {
		super(operation.id, operation.name);
		this.operation = operation;
		withMnemonic(operation.mnemonic);
		withAccelerator(KeyStroke.getKeyStroke(operation.keyCode, operation.modifiers));
	}

	@Override
	public void updateState(final ScoreEditor editor) {
		if (editor == null) {
			setEnabled(false);
			return;
		}
		setEnabled(switch (operation) {
		case ADD -> true;
		case DELETE -> editor.canDeleteStaff();
		case MOVE_UP -> editor.canMoveStaffUp();
		case MOVE_DOWN -> editor.canMoveStaffDown();
		});
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		switch (operation) {
		case ADD -> editor.appendStaff();
		case DELETE -> editor.removeFocusedStaff();
		case MOVE_UP -> editor.moveFocusedStaff(-1);
		case MOVE_DOWN -> editor.moveFocusedStaff(1);
		}
	}

}
