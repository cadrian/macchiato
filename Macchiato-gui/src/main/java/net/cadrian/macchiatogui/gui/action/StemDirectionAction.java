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
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.Action;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class StemDirectionAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final StemDirection direction;
	private final BooleanSupplier isSelectedSupplier;
	private final Consumer<Boolean> onToggleConsumer;

	public StemDirectionAction(final StemDirection direction, final String id, final String name, final int mnemonic,
			final KeyStroke accelerator, final BooleanSupplier isSelectedSupplier,
			final Consumer<Boolean> onToggleConsumer) {
		super(id, name);
		this.direction = direction;
		this.isSelectedSupplier = isSelectedSupplier;
		this.onToggleConsumer = onToggleConsumer;
		withMnemonic(mnemonic);
		withAccelerator(accelerator);
		withDescription(name);
	}

	public void syncState() {
		if (isSelectedSupplier != null) {
			putValue(Action.SELECTED_KEY, isSelectedSupplier.getAsBoolean());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (editor.hasSelection()) {
			editor.toggleStemDirectionOnSelection(direction);
			syncState();
		} else if (isSelectedSupplier != null && onToggleConsumer != null) {
			final boolean next = !isSelectedSupplier.getAsBoolean();
			putValue(Action.SELECTED_KEY, next);
			onToggleConsumer.accept(next);
		}
	}

}
