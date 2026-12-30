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
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.Action;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ToggleCrosshairAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final BooleanSupplier selectedSupplier;
	private final Consumer<Boolean> onToggle;

	public ToggleCrosshairAction(final BooleanSupplier selectedSupplier, final Consumer<Boolean> onToggle) {
		super(ActionId.VIEW_SHOW_CROSSHAIR, "Show Crosshair");
		this.selectedSupplier = selectedSupplier;
		this.onToggle = onToggle;
		withMnemonic(KeyEvent.VK_C);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, 0));
		withDescription("Show Crosshair");
	}

	public void syncState() {
		if (selectedSupplier != null) {
			putValue(Action.SELECTED_KEY, selectedSupplier.getAsBoolean());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (selectedSupplier != null && onToggle != null) {
			final boolean next = !selectedSupplier.getAsBoolean();
			putValue(Action.SELECTED_KEY, next);
			onToggle.accept(next);
		}
	}

}
