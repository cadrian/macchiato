package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class ViewMenu extends JMenu {

	private static final long serialVersionUID = 4455800057053531109L;

	public ViewMenu(final ApplicationContext context) {
		super("View");
		setMnemonic(KeyEvent.VK_V);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.VIEW_LABEL_PANEL));
		add(reg.get(ActionId.VIEW_BAR_NUMBER_PANEL));
		addSeparator();
		add(reg.get(ActionId.VIEW_LAYERING_MODE));
		add(reg.get(ActionId.VIEW_SHOW_CROSSHAIR));
		addSeparator();
		add(reg.get(ActionId.VIEW_VIEWER_MODE));
		addSeparator();
		add(reg.get(ActionId.VIEW_ZOOM_IN));
		add(reg.get(ActionId.VIEW_ZOOM_OUT));
		add(reg.get(ActionId.VIEW_ZOOM_DIALOG));
		add(reg.get(ActionId.VIEW_RESET_ZOOM));
		addSeparator();
		add(reg.get(ActionId.VIEW_STATUS_BAR));
	}

}
