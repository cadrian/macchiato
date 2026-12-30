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

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.Action;
import javax.swing.KeyStroke;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class TestNoteEntryShortcuts {

	@Test
	public void numericKeysMapToConfirmedDurationsAndAccidentals() {
		final ActionRegistry registry = new ActionRegistry();
		ActionInitializer.initialize(registry, new ApplicationContext());

		// 0 and 3 both select Quarter; 1 Whole; 2 Half; 4 Eighth; 5 16th; 6 32nd.
		assertKey(registry, ActionId.NOTE_DURATION_QUARTER, KeyEvent.VK_0, 0);
		assertKey(registry, ActionId.NOTE_DURATION_WHOLE, KeyEvent.VK_1, 0);
		assertKey(registry, ActionId.NOTE_DURATION_HALF, KeyEvent.VK_2, 0);
		assertKey(registry, ActionId.NOTE_DURATION_QUARTER, KeyEvent.VK_3, 0);
		assertKey(registry, ActionId.NOTE_DURATION_EIGHTH, KeyEvent.VK_4, 0);
		assertKey(registry, ActionId.NOTE_DURATION_SIXTEENTH, KeyEvent.VK_5, 0);
		assertKey(registry, ActionId.NOTE_DURATION_THIRTYSECOND, KeyEvent.VK_6, 0);

		// Numpad mirrors the number row.
		assertKey(registry, ActionId.NOTE_DURATION_QUARTER, KeyEvent.VK_NUMPAD0, 0);
		assertKey(registry, ActionId.NOTE_DURATION_QUARTER, KeyEvent.VK_NUMPAD3, 0);
		assertKey(registry, ActionId.NOTE_DURATION_WHOLE, KeyEvent.VK_NUMPAD1, 0);
		assertKey(registry, ActionId.NOTE_DURATION_THIRTYSECOND, KeyEvent.VK_NUMPAD6, 0);

		// 7 Natural, 8 Flat, 9 Sharp.
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_NATURAL, KeyEvent.VK_7, 0);
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_FLAT, KeyEvent.VK_8, 0);
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_SHARP, KeyEvent.VK_9, 0);
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_NATURAL, KeyEvent.VK_NUMPAD7, 0);
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_FLAT, KeyEvent.VK_NUMPAD8, 0);
		assertKey(registry, ActionId.NOTE_ACCIDENTAL_SHARP, KeyEvent.VK_NUMPAD9, 0);

		// +/- duration steps do not conflict with = grace or Ctrl+/- zoom.
		assertKey(registry, ActionId.NOTE_DURATION_AUGMENT, KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK);
		assertKey(registry, ActionId.NOTE_DURATION_AUGMENT, KeyEvent.VK_ADD, 0);
		assertKey(registry, ActionId.NOTE_DURATION_DIMINISH, KeyEvent.VK_MINUS, 0);
		assertKey(registry, ActionId.NOTE_DURATION_DIMINISH, KeyEvent.VK_SUBTRACT, 0);
		assertKey(registry, ActionId.NOTE_DURATION_GRACE, KeyEvent.VK_EQUALS, 0);
		assertKey(registry, ActionId.VIEW_ZOOM_IN, KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK);
		assertKey(registry, ActionId.VIEW_ZOOM_OUT, KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK);

		assertKey(registry, ActionId.NOTE_ACCIDENTAL_COURTESY, KeyEvent.VK_LEFT_PARENTHESIS, 0);
		assertKey(registry, ActionId.NOTE_NOTEHEAD, KeyEvent.VK_Q, 0);
		assertTrue(registry.get(ActionId.NOTE_ACCIDENTAL_DOUBLE_FLAT) instanceof SelectAccidentalAction);
		assertTrue(registry.get(ActionId.NOTE_ACCIDENTAL_DOUBLE_SHARP) instanceof SelectAccidentalAction);
		assertTrue(registry.get(ActionId.NOTE_ACCIDENTAL_COURTESY) instanceof SelectCourtesyAction);

		// 64th is a real duration action without a numeric accelerator.
		final Action sixtyFourth = registry.get(ActionId.NOTE_DURATION_SIXTYFOURTH);
		assertTrue(sixtyFourth instanceof SelectNoteDurationAction);
		assertNull(sixtyFourth.getValue(Action.ACCELERATOR_KEY));
		assertTrue(((BaseAction) sixtyFourth).getSecondaryKeyStrokes().isEmpty());
	}

	private static void assertKey(final ActionRegistry registry, final String id, final int keyCode,
			final int modifiers) {
		final Action action = registry.get(id);
		final KeyStroke requested = KeyStroke.getKeyStroke(keyCode, modifiers);
		final boolean matches = requested.equals(action.getValue(Action.ACCELERATOR_KEY))
				|| (action instanceof final BaseAction base && base.getSecondaryKeyStrokes().contains(requested));
		assertTrue("missing key binding " + requested + " for " + id, matches);
	}

}
