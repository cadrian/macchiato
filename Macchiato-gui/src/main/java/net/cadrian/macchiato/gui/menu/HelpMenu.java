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
package net.cadrian.macchiato.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiato.context.ApplicationContext;

public class HelpMenu extends JMenu {

	private static final long serialVersionUID = 2525247617107964381L;

	private final JMenuItem helpItem;
	private final JMenuItem aboutItem;

	HelpMenu(final ApplicationContext context) {
		super("Tools");
		setMnemonic(KeyEvent.VK_H);

		helpItem = new JMenuItem("Help", KeyEvent.VK_H);
		helpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
		helpItem.addActionListener(e -> context.getHelpActions().showHelp());
		add(helpItem);

		addSeparator();

		aboutItem = new JMenuItem("About…", KeyEvent.VK_A);
		aboutItem.addActionListener(e -> context.getHelpActions().showAbout());
	}

	public JMenuItem getHelpItem() {
		return helpItem;
	}

	public JMenuItem getAboutItem() {
		return aboutItem;
	}

}
