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

public class ViewMenu extends JMenu {

	private static final long serialVersionUID = -3601912254669499745L;

	private final JCheckBoxMenuItem showLabelPanelItem;
	private final JCheckBoxMenuItem showBarNumberPanelItem;
	private final JCheckBoxMenuItem layeringInEditModeItem;
	private final JCheckBoxMenuItem viewerModeItem;
	private final JMenuItem zoomInItem;
	private final JMenuItem zoomOutItem;
	private final JMenuItem resetZoomItem;
	private final JCheckBoxMenuItem statusBarItem;

	ViewMenu(final ApplicationContext context) {
		super("View");
		setMnemonic(KeyEvent.VK_V);

		showLabelPanelItem = new JCheckBoxMenuItem("Show Label Panel", true);
		showLabelPanelItem.setMnemonic(KeyEvent.VK_L);
		showLabelPanelItem
				.addActionListener(e -> context.getViewActions().showLabelPanel(showLabelPanelItem.isSelected()));
		showLabelPanelItem.setEnabled(false);
		add(showLabelPanelItem);
		showBarNumberPanelItem = new JCheckBoxMenuItem("Show Bar Number Panel", true);
		showBarNumberPanelItem.setMnemonic(KeyEvent.VK_B);
		showBarNumberPanelItem.addActionListener(
				e -> context.getViewActions().showBarNumberPanel(showBarNumberPanelItem.isSelected()));
		showBarNumberPanelItem.setEnabled(false);
		add(showBarNumberPanelItem);

		addSeparator();

		layeringInEditModeItem = new JCheckBoxMenuItem("Layering in Edit Mode", true);
		layeringInEditModeItem.addActionListener(
				e -> context.getViewActions().setLayeringInEditMode(layeringInEditModeItem.isSelected()));
		layeringInEditModeItem.setEnabled(false);
		add(layeringInEditModeItem);
		viewerModeItem = new JCheckBoxMenuItem("Viewer Mode", false);
		viewerModeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
		viewerModeItem.addActionListener(e -> context.getViewActions().setViewerMode(viewerModeItem.isSelected()));
		viewerModeItem.setEnabled(false);
		add(viewerModeItem);

		addSeparator();

		zoomInItem = new JMenuItem("Zoom In", KeyEvent.VK_I);
		zoomInItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK));
		zoomInItem.addActionListener(e -> context.getViewActions().zoomIn());
		zoomInItem.setEnabled(false);
		add(zoomInItem);
		zoomOutItem = new JMenuItem("Zoom Out", KeyEvent.VK_O);
		zoomOutItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK));
		zoomOutItem.addActionListener(e -> context.getViewActions().zoomOut());
		zoomOutItem.setEnabled(false);
		add(zoomOutItem);
		resetZoomItem = new JMenuItem("Reset Zoom", KeyEvent.VK_R);
		resetZoomItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK));
		resetZoomItem.addActionListener(e -> context.getViewActions().resetZoom());
		resetZoomItem.setEnabled(false);
		add(resetZoomItem);

		addSeparator();

		statusBarItem = new JCheckBoxMenuItem("Status Bar", true);
		statusBarItem.addActionListener(e -> context.getViewActions().showStatusBar(statusBarItem.isSelected()));
		statusBarItem.setEnabled(false);
		add(statusBarItem);
	}

	public JCheckBoxMenuItem getShowLabelPanelItem() {
		return showLabelPanelItem;
	}

	public JCheckBoxMenuItem getShowBarNumberPanelItem() {
		return showBarNumberPanelItem;
	}

	public JCheckBoxMenuItem getLayeringInEditModeItem() {
		return layeringInEditModeItem;
	}

	public JCheckBoxMenuItem getViewerModeItem() {
		return viewerModeItem;
	}

	public JMenuItem getZoomInItem() {
		return zoomInItem;
	}

	public JMenuItem getZoomOutItem() {
		return zoomOutItem;
	}

	public JMenuItem getResetZoomItem() {
		return resetZoomItem;
	}

	public JCheckBoxMenuItem getStatusBarItem() {
		return statusBarItem;
	}

}
