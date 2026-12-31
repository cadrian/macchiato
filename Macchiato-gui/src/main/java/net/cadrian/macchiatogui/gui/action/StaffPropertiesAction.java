/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class StaffPropertiesAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public StaffPropertiesAction() {
		super(ActionId.STAFF_PROPERTIES, "Staff Properties…");
		withMnemonic(KeyEvent.VK_P);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.editStaffProperties();
	}

}
