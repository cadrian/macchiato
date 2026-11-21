package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class EditMenu extends JMenu {

	private static final long serialVersionUID = 8929592041754681236L;

	public EditMenu(final ApplicationContext context) {
		super("Edit");
		setMnemonic(KeyEvent.VK_E);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.EDIT_UNDO));
		add(reg.get(ActionId.EDIT_REDO));
		addSeparator();
		add(reg.get(ActionId.EDIT_CUT));
		add(reg.get(ActionId.EDIT_COPY));
		add(reg.get(ActionId.EDIT_PASTE));
		addSeparator();
		add(reg.get(ActionId.EDIT_REMOVE_CHORD_NOTE));
		add(reg.get(ActionId.EDIT_BEAM));
		add(reg.get(ActionId.EDIT_TRIPLET));
		addSeparator();
		add(reg.get(ActionId.EDIT_FIND));
		add(reg.get(ActionId.EDIT_FIND_NEXT));
		add(reg.get(ActionId.EDIT_FIND_PREVIOUS));
		addSeparator();
		add(reg.get(ActionId.EDIT_GOTO_BAR));
		addSeparator();
		add(reg.get(ActionId.EDIT_LYRICS_EDITOR));
		addSeparator();
		add(reg.get(ActionId.EDIT_PROPERTIES));
	}

}
