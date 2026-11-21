package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class SelectToHomeAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public SelectToHomeAction() {
		super(ActionId.SELECT_TO_HOME, "Select to Home");
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, InputEvent.SHIFT_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.selectToHome();
	}

}
