package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class RedoAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public RedoAction() {
		super(ActionId.EDIT_REDO, "Redo");
		withMnemonic(KeyEvent.VK_R);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	public void updateState(final ScoreEditor editor) {
		setEnabled(editor != null && editor.canRedo());
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.redo();
	}

}
