/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class ShowUserToolAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onShow;

	public ShowUserToolAction(final Runnable onShow) {
		super(ActionId.TOOLS_USER_TOOL, "User Tool…");
		this.onShow = onShow;
		withMnemonic(KeyEvent.VK_U);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onShow != null) {
			onShow.run();
		}
	}
}
