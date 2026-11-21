package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class HelpMenu extends JMenu {

	private static final long serialVersionUID = 753696884639943564L;

	public HelpMenu(final ApplicationContext context) {
		super("Help");
		setMnemonic(KeyEvent.VK_H);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.HELP_HELP));
		addSeparator();
		add(reg.get(ActionId.HELP_ABOUT));
	}

}
