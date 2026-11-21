package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class RemoveChordNoteAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public RemoveChordNoteAction() {
		super(ActionId.EDIT_REMOVE_CHORD_NOTE, "Remove Chord Note");
		withMnemonic(KeyEvent.VK_M);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.removeChordNote();
	}

}
