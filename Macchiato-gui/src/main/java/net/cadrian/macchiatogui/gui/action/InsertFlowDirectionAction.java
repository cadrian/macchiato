/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class InsertFlowDirectionAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public InsertFlowDirectionAction() {
		super(ActionId.INSERT_FLOW_DIRECTION, "Flow Direction…");
		withMnemonic(KeyEvent.VK_F);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_W, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.insertFlowDirection();
	}

}
