package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class ToolsMenu extends JMenu {

	private static final long serialVersionUID = 6736423927651086055L;

	public ToolsMenu(final ApplicationContext context) {
		super("Tools");
		setMnemonic(KeyEvent.VK_T);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.TOOLS_MUTE_LIST));
		add(reg.get(ActionId.TOOLS_TRANSPOSE_STAFF));
		add(reg.get(ActionId.TOOLS_MANAGE_OBJECTS));
		add(reg.get(ActionId.TOOLS_USER_TOOL));
		addSeparator();
		add(reg.get(ActionId.TOOLS_OPTIONS));
	}

}
