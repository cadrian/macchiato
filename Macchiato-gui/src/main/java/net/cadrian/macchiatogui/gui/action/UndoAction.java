package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class UndoAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public UndoAction() {
		super(ActionId.EDIT_UNDO, "Undo");
		withMnemonic(KeyEvent.VK_U);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	public void updateState(final ScoreEditor editor) {
		setEnabled(editor != null && editor.canUndo());
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.undo();
	}

}
