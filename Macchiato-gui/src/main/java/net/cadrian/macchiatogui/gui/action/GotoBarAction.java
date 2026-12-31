/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class GotoBarAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public GotoBarAction() {
		super(ActionId.EDIT_GOTO_BAR, "Go to Bar…");
		withMnemonic(KeyEvent.VK_G);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.gotoBar();
	}

}
