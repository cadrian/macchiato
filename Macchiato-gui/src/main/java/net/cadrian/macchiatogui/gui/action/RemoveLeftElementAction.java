package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class RemoveLeftElementAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public RemoveLeftElementAction() {
		super(ActionId.EDIT_REMOVE_LEFT_ELEMENT, "Remove Left Element");
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.removeLeftElement();
	}

}
