package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class ShowOptionsAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onShowOptions;

	public ShowOptionsAction(final Runnable onShowOptions) {
		super(ActionId.TOOLS_OPTIONS, "Options…");
		this.onShowOptions = onShowOptions;
		withMnemonic(KeyEvent.VK_O);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onShowOptions != null) {
			onShowOptions.run();
		}
	}

}
