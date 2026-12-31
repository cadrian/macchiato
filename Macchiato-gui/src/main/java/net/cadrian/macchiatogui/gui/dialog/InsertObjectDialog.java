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
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

import net.cadrian.macchiatogui.script.plugin.PluginDescriptor;

public class InsertObjectDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JList<String> list;
	private String selected;

	public InsertObjectDialog(final Window parent, final List<PluginDescriptor> descriptors) {
		super(parent, "Insert Custom Object", ModalityType.APPLICATION_MODAL);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		final DefaultListModel<String> model = new DefaultListModel<>();
		for (final PluginDescriptor descriptor : descriptors) {
			model.addElement(descriptor.getObjectType());
		}
		list = new JList<>(model);
		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		if (!model.isEmpty()) {
			list.setSelectedIndex(0);
		}
		final JScrollPane scroll = new JScrollPane(list);
		scroll.setPreferredSize(new Dimension(320, 260));
		final JButton ok = new JButton("OK");
		final JButton cancel = new JButton("Cancel");
		ok.addActionListener(e -> {
			selected = list.getSelectedValue();
			dispose();
		});
		cancel.addActionListener(e -> cancel());
		DialogSupport.bindEscapeToCancel(this, this::cancel);
		getRootPane().setDefaultButton(ok);
		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(scroll, BorderLayout.CENTER);
		content.add(DialogSupport.createButtonBar(ok, cancel), BorderLayout.SOUTH);
		setContentPane(content);
		pack();
		setLocationRelativeTo(parent);
	}

	public String showDialog() {
		setVisible(true);
		return selected;
	}

	private void cancel() {
		selected = null;
		dispose();
	}

}
