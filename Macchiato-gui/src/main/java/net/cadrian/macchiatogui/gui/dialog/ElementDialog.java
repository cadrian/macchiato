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
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;

import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public abstract class ElementDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JTabbedPane tabs = new JTabbedPane();
	private boolean ok;

	protected ElementDialog(final Window parent, final String title) {
		super(parent, title, ModalityType.APPLICATION_MODAL);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(tabs, BorderLayout.CENTER);
		content.add(createButtons(), BorderLayout.SOUTH);

		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::cancel);
	}

	protected void addTab(final String title, final Component component) {
		tabs.addTab(title, component);
	}

	protected void selectTab(final int index) {
		tabs.setSelectedIndex(index);
	}

	private JToolBar createButtons() {
		final JButton okButton = new JButton("OK");
		final JButton cancelButton = new JButton("Cancel");
		okButton.addActionListener(e -> {
			if (apply()) {
				ok = true;
				dispose();
			}
		});
		cancelButton.addActionListener(e -> cancel());
		getRootPane().setDefaultButton(okButton);
		return DialogSupport.createButtonBar(okButton, cancelButton);
	}

	private void cancel() {
		ok = false;
		dispose();
	}

	protected abstract boolean apply();

	public abstract VisibleElement getElement();

	public boolean showDialog() {
		pack();
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return ok;
	}

}
