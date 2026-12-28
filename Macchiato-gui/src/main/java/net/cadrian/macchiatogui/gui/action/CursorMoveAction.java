package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class CursorMoveAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Direction {
		LEFT(ActionId.CURSOR_LEFT, "Cursor Left", KeyEvent.VK_LEFT, 0, KeyEvent.VK_KP_LEFT),
		RIGHT(ActionId.CURSOR_RIGHT, "Cursor Right", KeyEvent.VK_RIGHT, 0, KeyEvent.VK_KP_RIGHT),
		UP(ActionId.CURSOR_UP, "Cursor Up", KeyEvent.VK_UP, 0, KeyEvent.VK_KP_UP),
		DOWN(ActionId.CURSOR_DOWN, "Cursor Down", KeyEvent.VK_DOWN, 0, KeyEvent.VK_KP_DOWN),
		UP_OCTAVE(ActionId.CURSOR_UP_OCTAVE, "Cursor Up Octave", KeyEvent.VK_UP, InputEvent.CTRL_DOWN_MASK,
				KeyEvent.VK_KP_UP),
		DOWN_OCTAVE(ActionId.CURSOR_DOWN_OCTAVE, "Cursor Down Octave", KeyEvent.VK_DOWN, InputEvent.CTRL_DOWN_MASK,
				KeyEvent.VK_KP_DOWN),
		LEFT_BAR(ActionId.CURSOR_LEFT_BAR, "Cursor Left Bar", KeyEvent.VK_LEFT, InputEvent.CTRL_DOWN_MASK, null),
		RIGHT_BAR(ActionId.CURSOR_RIGHT_BAR, "Cursor Right Bar", KeyEvent.VK_RIGHT, InputEvent.CTRL_DOWN_MASK, null),
		HOME(ActionId.CURSOR_HOME, "Cursor Home", KeyEvent.VK_HOME, 0, null),
		END(ActionId.CURSOR_END, "Cursor End", KeyEvent.VK_END, 0, null);

		private final String id;
		private final String name;
		private final int keyCode;
		private final int modifiers;
		private final Integer secondaryKeyCode;

		Direction(final String id, final String name, final int keyCode, final int modifiers,
				final Integer secondaryKeyCode) {
			this.id = id;
			this.name = name;
			this.keyCode = keyCode;
			this.modifiers = modifiers;
			this.secondaryKeyCode = secondaryKeyCode;
		}
	}

	private final Direction direction;

	public CursorMoveAction(final Direction direction) {
		super(direction.id, direction.name);
		this.direction = direction;
		withAccelerator(KeyStroke.getKeyStroke(direction.keyCode, direction.modifiers));
		if (direction.secondaryKeyCode != null) {
			withSecondaryKeyStroke(KeyStroke.getKeyStroke(direction.secondaryKeyCode, direction.modifiers));
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		switch (direction) {
		case LEFT -> editor.cursorLeft();
		case RIGHT -> editor.cursorRight();
		case UP -> editor.cursorUp();
		case DOWN -> editor.cursorDown();
		case UP_OCTAVE -> editor.cursorUpOctave();
		case DOWN_OCTAVE -> editor.cursorDownOctave();
		case LEFT_BAR -> editor.cursorLeftBar();
		case RIGHT_BAR -> editor.cursorRightBar();
		case HOME -> editor.cursorHome();
		case END -> editor.cursorEnd();
		}
	}

}
