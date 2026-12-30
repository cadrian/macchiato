package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class FileMenu extends JMenu {

	private static final long serialVersionUID = 5441371504383013411L;

	public FileMenu(final ApplicationContext context) {
		super("File");
		setMnemonic(KeyEvent.VK_F);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.FILE_NEW));
		add(reg.get(ActionId.FILE_OPEN));
		addSeparator();
		add(reg.get(ActionId.FILE_SAVE));
		add(reg.get(ActionId.FILE_SAVE_AS));
		add(reg.get(ActionId.FILE_SAVE_ALL));
		addSeparator();
		add(reg.get(ActionId.FILE_INFO));
		add(reg.get(ActionId.FILE_PAGE_SETUP));
		add(reg.get(ActionId.FILE_PRINT_PREVIEW));
		add(reg.get(ActionId.FILE_PRINT));
		add(reg.get(ActionId.FILE_EXPORT_PDF));
		addSeparator();
		add(reg.get(ActionId.FILE_HISTORY));
		addSeparator();
		add(reg.get(ActionId.FILE_QUIT));
	}

}
