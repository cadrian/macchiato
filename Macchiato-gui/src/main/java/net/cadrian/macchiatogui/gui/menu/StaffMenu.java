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

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class StaffMenu extends JMenu {

	private static final long serialVersionUID = -7697150899771702831L;

	private final JMenuItem addStaffItem;
	private final JMenuItem removeStaffItem;
	private final JMenuItem moveStaffUpItem;
	private final JMenuItem moveStaffDownItem;
	private final JCheckBoxMenuItem muteStaffItem;
	private final JCheckBoxMenuItem bracketWithNextItem;
	private final JCheckBoxMenuItem braceWithNextItem;
	private final JCheckBoxMenuItem connectBarsItem;
	private final JCheckBoxMenuItem layerWithNextItem;
	private final JMenuItem staffPropertiesItem;

	StaffMenu(final ApplicationContext context) {
		super("Staff");
		setMnemonic(KeyEvent.VK_S);

		addStaffItem = new JMenuItem("Add Staff", KeyEvent.VK_A);
		addStaffItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK));
		addStaffItem.addActionListener(e -> context.getStaffActions().addStaff());
		addStaffItem.setEnabled(false);
		add(addStaffItem);
		removeStaffItem = new JMenuItem("Delete Staff", KeyEvent.VK_D);
		removeStaffItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK));
		removeStaffItem.addActionListener(e -> context.getStaffActions().deleteStaff());
		removeStaffItem.setEnabled(false);
		add(removeStaffItem);

		addSeparator();

		moveStaffUpItem = new JMenuItem("Move Staff Up", KeyEvent.VK_U);
		moveStaffUpItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		moveStaffUpItem.addActionListener(e -> context.getStaffActions().moveStaffUp());
		moveStaffUpItem.setEnabled(false);
		add(moveStaffUpItem);
		moveStaffDownItem = new JMenuItem("Move Staff Down", KeyEvent.VK_O);
		moveStaffDownItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
		moveStaffDownItem.addActionListener(e -> context.getStaffActions().moveStaffDown());
		moveStaffDownItem.setEnabled(false);
		add(moveStaffDownItem);

		addSeparator();

		muteStaffItem = new JCheckBoxMenuItem("Mute Staff", false);
		muteStaffItem.setMnemonic(KeyEvent.VK_M);
		muteStaffItem.addActionListener(e -> context.getStaffActions().setMuteStaff(muteStaffItem.isSelected()));
		muteStaffItem.setEnabled(false);
		add(muteStaffItem);
		bracketWithNextItem = new JCheckBoxMenuItem("Bracket with Next", false);
		bracketWithNextItem.setMnemonic(KeyEvent.VK_B);
		bracketWithNextItem
				.addActionListener(e -> context.getStaffActions().setBracketWithNext(bracketWithNextItem.isSelected()));
		bracketWithNextItem.setEnabled(false);
		add(bracketWithNextItem);
		braceWithNextItem = new JCheckBoxMenuItem("Brace with Next", false);
		braceWithNextItem.setMnemonic(KeyEvent.VK_R);
		braceWithNextItem
				.addActionListener(e -> context.getStaffActions().setBraceWithNext(braceWithNextItem.isSelected()));
		braceWithNextItem.setEnabled(false);
		add(braceWithNextItem);
		connectBarsItem = new JCheckBoxMenuItem("Connect Bars", false);
		connectBarsItem.setMnemonic(KeyEvent.VK_C);
		connectBarsItem.addActionListener(e -> context.getStaffActions().setConnectBars(connectBarsItem.isSelected()));
		connectBarsItem.setEnabled(false);
		add(connectBarsItem);
		layerWithNextItem = new JCheckBoxMenuItem("Layer with Next", false);
		layerWithNextItem.setMnemonic(KeyEvent.VK_L);
		layerWithNextItem
				.addActionListener(e -> context.getStaffActions().setLayerWithNext(layerWithNextItem.isSelected()));
		layerWithNextItem.setEnabled(false);
		add(layerWithNextItem);

		addSeparator();

		staffPropertiesItem = new JMenuItem("Staff Properties…", KeyEvent.VK_P);
		staffPropertiesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
		staffPropertiesItem.addActionListener(e -> context.getStaffActions().showStaffProperties());
		staffPropertiesItem.setEnabled(false);
	}

	public JMenuItem getAddStaffItem() {
		return addStaffItem;
	}

	public JMenuItem getRemoveStaffItem() {
		return removeStaffItem;
	}

	public JMenuItem getMoveStaffUpItem() {
		return moveStaffUpItem;
	}

	public JMenuItem getMoveStaffDownItem() {
		return moveStaffDownItem;
	}

	public JCheckBoxMenuItem getMuteStaffItem() {
		return muteStaffItem;
	}

	public JCheckBoxMenuItem getBracketWithNextItem() {
		return bracketWithNextItem;
	}

	public JCheckBoxMenuItem getBraceWithNextItem() {
		return braceWithNextItem;
	}

	public JCheckBoxMenuItem getConnectBarsItem() {
		return connectBarsItem;
	}

	public JCheckBoxMenuItem getLayerWithNextItem() {
		return layerWithNextItem;
	}

	public JMenuItem getStaffPropertiesItem() {
		return staffPropertiesItem;
	}

}
