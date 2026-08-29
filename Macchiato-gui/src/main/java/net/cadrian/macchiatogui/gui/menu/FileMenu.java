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

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class FileMenu extends JMenu {

	private static final long serialVersionUID = 5441371504383013411L;

	private final JMenuItem newItem;
	private final JMenuItem openItem;
	private final JMenuItem saveItem;
	private final JMenuItem saveAsItem;
	private final JMenuItem saveAllItem;
	private final JMenuItem infoItem;
	private final JMenuItem historyItem;
	private final JMenuItem quitItem;

	FileMenu(final ApplicationContext context) {
		super("File");
		setMnemonic(KeyEvent.VK_F);

		newItem = new JMenuItem("New…", KeyEvent.VK_N);
		newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
		newItem.addActionListener(e -> context.getFileActions().newFile());
		add(newItem);
		openItem = new JMenuItem("Open…", KeyEvent.VK_O);
		openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
		openItem.addActionListener(e -> context.getFileActions().openFile());
		add(openItem);

		addSeparator();

		saveItem = new JMenuItem("Save", KeyEvent.VK_S);
		saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
		saveItem.addActionListener(e -> context.getFileActions().saveFile());
		saveItem.setEnabled(false);
		add(saveItem);
		saveAsItem = new JMenuItem("Save As…", KeyEvent.VK_A);
		saveAsItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		saveAsItem.addActionListener(e -> context.getFileActions().saveFileAs());
		saveAsItem.setEnabled(false);
		add(saveAsItem);
		saveAllItem = new JMenuItem("Save All", KeyEvent.VK_L);
		saveAllItem.addActionListener(e -> context.getFileActions().saveAllFiles());
		add(saveAllItem);

		addSeparator();

		infoItem = new JMenuItem("Info", KeyEvent.VK_I);
		infoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, InputEvent.CTRL_DOWN_MASK));
		infoItem.addActionListener(e -> context.getFileActions().showFileInfo());
		infoItem.setEnabled(false);
		add(infoItem);

		addSeparator();

		historyItem = new JMenuItem("History", KeyEvent.VK_H);
		historyItem.addActionListener(e -> context.getFileActions().showFileHistory());
		historyItem.setEnabled(false);
		add(historyItem);

		addSeparator();

		quitItem = new JMenuItem("Quit", KeyEvent.VK_Q);
		quitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
		quitItem.addActionListener(e -> context.getFileActions().quitApplication());
		add(quitItem);
	}

	public JMenuItem getNewItem() {
		return newItem;
	}

	public JMenuItem getOpenItem() {
		return openItem;
	}

	public JMenuItem getSaveItem() {
		return saveItem;
	}

	public JMenuItem getSaveAsItem() {
		return saveAsItem;
	}

	public JMenuItem getSaveAllItem() {
		return saveAllItem;
	}

	public JMenuItem getInfoItem() {
		return infoItem;
	}

	public JMenuItem getHistoryItem() {
		return historyItem;
	}

}
