package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class ShowAboutAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onShowAbout;

	public ShowAboutAction(final Runnable onShowAbout) {
		super(ActionId.HELP_ABOUT, "About…");
		this.onShowAbout = onShowAbout;
		withMnemonic(KeyEvent.VK_A);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onShowAbout != null) {
			onShowAbout.run();
		}
	}

}
