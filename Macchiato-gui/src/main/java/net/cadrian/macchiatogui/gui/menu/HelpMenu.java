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

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import javax.swing.UIManager.LookAndFeelInfo;
import javax.swing.UnsupportedLookAndFeelException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class HelpMenu extends JMenu {

	private static final Logger LOGGER = LoggerFactory.getLogger(HelpMenu.class);

	private static final long serialVersionUID = 2525247617107964381L;

	private final JMenuItem helpItem;
	private final JMenuItem aboutItem;

	HelpMenu(final ApplicationContext context) {
		super("Help");
		setMnemonic(KeyEvent.VK_H);

		helpItem = new JMenuItem("Help", KeyEvent.VK_H);
		helpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
		helpItem.addActionListener(e -> context.getHelpActions().showHelp());
		add(helpItem);

		addSeparator();

		final JMenu laf = new JMenu("Look and Feel");
		final LookAndFeelInfo[] installedLafs = UIManager.getInstalledLookAndFeels();
		final ButtonGroup lafGroup = new ButtonGroup();
		for (final LookAndFeelInfo installedLaf : installedLafs) {
			final String className = installedLaf.getClassName();
			if (className.startsWith("com.formdev.flatlaf")) {
				final JRadioButtonMenuItem lafItem = new JRadioButtonMenuItem(installedLaf.getName());
				lafItem.addActionListener(e -> {
					try {
						LOGGER.info("Setting Look and Feel to " + installedLaf.getName());
						UIManager.setLookAndFeel(className);
						context.getHelpActions().lookAndFeelChanged(className);
					} catch (ClassNotFoundException | InstantiationException | IllegalAccessException
							| UnsupportedLookAndFeelException e1) {
						// TODO Auto-generated catch block
						e1.printStackTrace();
					}
				});
				if (UIManager.getLookAndFeel().getName().equals(installedLaf.getName())) {
					lafItem.setSelected(true);
				}
				lafGroup.add(lafItem);
				laf.add(lafItem);
			}
		}

		add(laf);

		addSeparator();

		aboutItem = new JMenuItem("About…", KeyEvent.VK_A);
		aboutItem.addActionListener(e -> context.getHelpActions().showAbout());
		add(aboutItem);
	}

	public JMenuItem getHelpItem() {
		return helpItem;
	}

	public JMenuItem getAboutItem() {
		return aboutItem;
	}

}
