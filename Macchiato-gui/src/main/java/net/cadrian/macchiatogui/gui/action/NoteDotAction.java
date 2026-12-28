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
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import javax.swing.Action;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class NoteDotAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Mode {
		CYCLE, DOUBLE
	}

	private final Mode mode;
	private final BooleanSupplier isSelectedSupplier;
	private final IntSupplier globalDotsSupplier;
	private final IntConsumer globalDotsConsumer;

	public NoteDotAction(final Mode mode, final String id, final String name, final int mnemonic,
			final KeyStroke accelerator, final BooleanSupplier isSelectedSupplier,
			final IntSupplier globalDotsSupplier, final IntConsumer globalDotsConsumer) {
		super(id, name);
		this.mode = mode;
		this.isSelectedSupplier = isSelectedSupplier;
		this.globalDotsSupplier = globalDotsSupplier;
		this.globalDotsConsumer = globalDotsConsumer;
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
			if (mode == Mode.CYCLE) {
				editor.cycleDotsOnSelection();
			} else {
				editor.toggleDotsOnSelection(2);
			}
			syncState();
		} else if (globalDotsSupplier != null && globalDotsConsumer != null) {
			final int current = globalDotsSupplier.getAsInt();
			final int next;
			if (mode == Mode.CYCLE) {
				next = (current + 1) % 3;
			} else {
				next = current == 2 ? 0 : 2;
			}
			globalDotsConsumer.accept(next);
			syncState();
		}
	}

}
