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
import java.util.function.Consumer;

import javax.swing.Action;
import javax.swing.KeyStroke;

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
	private final BooleanSupplier isSelectedSupplier;
	private final Consumer<Boolean> onToggleConsumer;

	public SlurTieAction(final Type type, final String id, final String name, final int mnemonic,
			final KeyStroke accelerator, final BooleanSupplier isSelectedSupplier,
			final Consumer<Boolean> onToggleConsumer) {
		super(id, name);
		this.type = type;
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
		LOGGER.info("slur/tie action type={} hasSelection={}", type, editor.hasSelection());
		if (editor.hasSelection()) {
			if (type == Type.SLUR) {
				editor.toggleSlurOnSelection();
			} else {
				editor.toggleTieOnSelection();
			}
			syncState();
		} else if (isSelectedSupplier != null && onToggleConsumer != null) {
			final boolean next = !isSelectedSupplier.getAsBoolean();
			putValue(Action.SELECTED_KEY, next);
			onToggleConsumer.accept(next);
		}
	}

}
