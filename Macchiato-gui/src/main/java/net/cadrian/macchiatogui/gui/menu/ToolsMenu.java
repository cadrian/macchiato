/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class ToolsMenu extends JMenu {

	private static final long serialVersionUID = 8911931991624254408L;

	private final JMenuItem muteListItem;
	private final JMenuItem transposeStaffItem;
	private final JMenuItem optionsItem;

	ToolsMenu(final ApplicationContext context) {
		super("Tools");
		setMnemonic(KeyEvent.VK_T);

		// TODO lots of items are missing here, add them later

		muteListItem = new JMenuItem("Mute List", KeyEvent.VK_M);
		muteListItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0));
		muteListItem.addActionListener(e -> context.getToolsActions().showMuteList());
		muteListItem.setEnabled(false);
		add(muteListItem);

		addSeparator();

		transposeStaffItem = new JMenuItem("Transpose Staff", KeyEvent.VK_T);
		transposeStaffItem.addActionListener(e -> context.getToolsActions().showTransposeStaff());
		transposeStaffItem.setEnabled(false);
		add(transposeStaffItem);

		addSeparator();

		optionsItem = new JMenuItem("Options…", KeyEvent.VK_O);
		optionsItem.addActionListener(e -> context.getToolsActions().showOptions());
		optionsItem.setEnabled(true);
		add(optionsItem);
	}

	public JMenuItem getMuteListItem() {
		return muteListItem;
	}

	public JMenuItem getTransposeStaffItem() {
		return transposeStaffItem;
	}

	public JMenuItem getOptionsItem() {
		return optionsItem;
	}

}
