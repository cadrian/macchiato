package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class EnterNoteAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public EnterNoteAction() {
		super(ActionId.ENTER_NOTE, "Enter Note");
		withMnemonic(KeyEvent.VK_N);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.insertNote();
	}

}
