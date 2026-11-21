package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class StaffNavigateAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public enum Direction {
		PREVIOUS(ActionId.STAFF_PREVIOUS, "Previous Staff", KeyEvent.VK_PAGE_UP),
		NEXT(ActionId.STAFF_NEXT, "Next Staff", KeyEvent.VK_PAGE_DOWN);

		private final String id;
		private final String name;
		private final int keyCode;

		Direction(final String id, final String name, final int keyCode) {
			this.id = id;
			this.name = name;
			this.keyCode = keyCode;
		}
	}

	private final Direction direction;

	public StaffNavigateAction(final Direction direction) {
		super(direction.id, direction.name);
		this.direction = direction;
		withAccelerator(KeyStroke.getKeyStroke(direction.keyCode, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		switch (direction) {
		case PREVIOUS -> editor.previousStaff();
		case NEXT -> editor.nextStaff();
		}
	}

}
