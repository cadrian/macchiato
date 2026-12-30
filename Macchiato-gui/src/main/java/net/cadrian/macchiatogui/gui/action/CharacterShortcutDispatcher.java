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

import java.awt.Component;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/**
 * Dispatches unmodified single-character shortcuts by the produced key
 * character instead of physical key plus modifier. This makes punctuation and
 * digit shortcuts work on layouts where those characters require Shift or
 * AltGr (for example AZERTY), while respecting text-entry focus.
 */
public final class CharacterShortcutDispatcher implements KeyEventDispatcher {

	private final ActionRegistry registry;
	private final Component scope;
	private final Map<Character, String> actionIds = new HashMap<>();

	public CharacterShortcutDispatcher(final ActionRegistry registry, final Component scope) {
		this.registry = registry;
		this.scope = scope;
		for (final Action action : registry.getAll()) {
			if (!(action instanceof final BaseAction base)) {
				continue;
			}
			final KeyStroke accelerator = (KeyStroke) action.getValue(Action.ACCELERATOR_KEY);
			if (accelerator == null || accelerator.getModifiers() != 0) {
				continue;
			}
			final Character ch = intendedChar(accelerator.getKeyCode());
			if (ch != null) {
				actionIds.putIfAbsent(ch, base.getId());
			}
		}
	}

	@Override
	public boolean dispatchKeyEvent(final KeyEvent e) {
		if (e.getID() != KeyEvent.KEY_PRESSED) {
			return false;
		}
		if (MenuSelectionManager.defaultManager().getSelectedPath().length > 0) {
			return false;
		}
		final int modifiers = e.getModifiersEx();
		if ((modifiers & (KeyEvent.CTRL_DOWN_MASK | KeyEvent.ALT_DOWN_MASK | KeyEvent.META_DOWN_MASK
				| KeyEvent.ALT_GRAPH_DOWN_MASK)) != 0) {
			return false;
		}
		char ch = e.getKeyChar();
		if (ch == KeyEvent.CHAR_UNDEFINED || !Character.isDefined(ch)) {
			return false;
		}
		ch = Character.toLowerCase(ch);
		final String id = actionIds.get(ch);
		if (id == null) {
			return false;
		}
		final KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
		final Window scopeWindow = SwingUtilities.getWindowAncestor(scope);
		if (scopeWindow == null || focusManager.getFocusedWindow() != scopeWindow) {
			return false;
		}
		final Component focus = focusManager.getFocusOwner();
		if (!(focus instanceof final JComponent component) || !SwingUtilities.isDescendingFrom(component, scope)) {
			return false;
		}
		if (component instanceof JTextComponent || SwingUtilities.getAncestorOfClass(JTextComponent.class, component) != null) {
			return false;
		}
		final Action action = registry.get(id);
		if (!action.isEnabled()) {
			return false;
		}
		action.actionPerformed(new ActionEvent(component, ActionEvent.ACTION_PERFORMED, id));
		e.consume();
		return true;
	}

	private static Character intendedChar(final int keyCode) {
		if (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9) {
			return (char) ('0' + keyCode - KeyEvent.VK_0);
		}
		if (keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z) {
			return Character.toLowerCase((char) ('a' + keyCode - KeyEvent.VK_A));
		}
		return switch (keyCode) {
		case KeyEvent.VK_PERIOD -> '.';
		case KeyEvent.VK_SLASH -> '/';
		case KeyEvent.VK_SEMICOLON -> ';';
		case KeyEvent.VK_COMMA -> ',';
		case KeyEvent.VK_EQUALS -> '=';
		case KeyEvent.VK_MINUS -> '-';
		case KeyEvent.VK_QUOTE -> '\'';
		case KeyEvent.VK_COLON -> ':';
		case KeyEvent.VK_LESS -> '<';
		case KeyEvent.VK_GREATER -> '>';
		case KeyEvent.VK_EXCLAMATION_MARK -> '!';
		case KeyEvent.VK_UNDERSCORE -> '_';
		case KeyEvent.VK_CIRCUMFLEX -> '^';
		case KeyEvent.VK_LEFT_PARENTHESIS -> '(';
		case KeyEvent.VK_TAB -> '\t';
		default -> null;
		};
	}

}
