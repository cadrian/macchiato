package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class StaffMenu extends JMenu {

	private static final long serialVersionUID = -7697150899771702831L;

	public StaffMenu(final ApplicationContext context) {
		super("Staff");
		setMnemonic(KeyEvent.VK_S);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.STAFF_ADD));
		add(reg.get(ActionId.STAFF_DELETE));
		addSeparator();
		add(reg.get(ActionId.STAFF_MOVE_UP));
		add(reg.get(ActionId.STAFF_MOVE_DOWN));
		addSeparator();
		add(reg.get(ActionId.STAFF_MUTE));
		add(reg.get(ActionId.STAFF_BRACKET_WITH_NEXT));
		add(reg.get(ActionId.STAFF_BRACE_WITH_NEXT));
		add(reg.get(ActionId.STAFF_CONNECT_BARS));
		add(reg.get(ActionId.STAFF_LAYER_WITH_NEXT));
		addSeparator();
		add(reg.get(ActionId.STAFF_PROPERTIES));
	}

}
