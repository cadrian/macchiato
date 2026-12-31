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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.script.plugin.PluginCatalog;
import net.cadrian.macchiatogui.script.plugin.PluginDescriptor;

public class ManageObjectsDialog extends JDialog {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER = LoggerFactory.getLogger(ManageObjectsDialog.class);

	private static final class ObjectsTableModel extends AbstractTableModel {
		private static final long serialVersionUID = 1L;
		private static final String[] COLUMNS = { "Object Type", "Script", "Version", "Status", "Enabled",
				"NWC 2.75a compatible" };

		private final PluginCatalog catalog;
		private List<PluginDescriptor> descriptors;

		ObjectsTableModel(final PluginCatalog catalog, final List<PluginDescriptor> descriptors) {
			this.catalog = catalog;
			this.descriptors = List.copyOf(descriptors);
		}

		void reload(final List<PluginDescriptor> descriptors) {
			this.descriptors = List.copyOf(descriptors);
			fireTableDataChanged();
		}

		@Override
		public int getRowCount() {
			return descriptors.size();
		}

		@Override
		public int getColumnCount() {
			return COLUMNS.length;
		}

		@Override
		public String getColumnName(final int column) {
			return COLUMNS[column];
		}

		@Override
		public Object getValueAt(final int row, final int column) {
			final PluginDescriptor descriptor = descriptors.get(row);
			return switch (column) {
			case 0 -> descriptor.getObjectType();
			case 1 -> descriptor.getScriptPath() == null ? "" : descriptor.getScriptPath().toString();
			case 2 -> descriptor.getVersion() == null ? "" : descriptor.getVersion();
			case 3 -> descriptor.getStatus();
			case 4 -> catalog.isEnabled(descriptor.getObjectType());
			case 5 -> catalog.isNwc275Compatible(descriptor.getObjectType());
			default -> "";
			};
		}

		@Override
		public boolean isCellEditable(final int row, final int column) {
			return column == 4 || column == 5;
		}

		@Override
		public Class<?> getColumnClass(final int column) {
			return column == 4 || column == 5 ? Boolean.class : String.class;
		}

		@Override
		public void setValueAt(final Object value, final int row, final int column) {
			if (!(value instanceof final Boolean bool)) {
				return;
			}
			final PluginDescriptor descriptor = descriptors.get(row);
			if (column == 4) {
				catalog.setEnabled(descriptor.getObjectType(), bool);
			} else if (column == 5) {
				catalog.setNwc275Compatible(descriptor.getObjectType(), bool);
			}
			fireTableCellUpdated(row, column);
		}
	}

	private final ApplicationContext context;
	private final PluginCatalog catalog;
	private final Score score;
	private final ObjectsTableModel model;
	private final JTable table;

	public ManageObjectsDialog(final Window parent, final ApplicationContext context, final PluginCatalog catalog,
			final Score score) {
		super(parent, "Manage Objects", ModalityType.APPLICATION_MODAL);
		this.context = context;
		this.catalog = catalog;
		this.score = score;
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		catalog.refresh();
		model = new ObjectsTableModel(catalog, catalog.getDescriptors(score));
		table = new JTable(model);
		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setFillsViewportHeight(true);
		table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
		table.getColumnModel().getColumn(0).setPreferredWidth(170);
		table.getColumnModel().getColumn(1).setPreferredWidth(320);
		table.getColumnModel().getColumn(2).setPreferredWidth(60);
		table.getColumnModel().getColumn(3).setPreferredWidth(260);
		table.getColumnModel().getColumn(4).setPreferredWidth(70);
		table.getColumnModel().getColumn(5).setPreferredWidth(150);
		table.setRowHeight(24);
		final DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
		headerRenderer.setHorizontalAlignment(SwingConstants.LEFT);
		table.getTableHeader().setDefaultRenderer(headerRenderer);

		final JScrollPane scroll = new JScrollPane(table);
		scroll.setPreferredSize(new Dimension(1000, 360));
		final JButton refreshButton = new JButton("Refresh");
		refreshButton.addActionListener(e -> refresh());
		final JButton closeButton = new JButton("Close");
		closeButton.addActionListener(e -> closeDialog());
		final JToolBar buttons = DialogSupport.createButtonBar(refreshButton, closeButton);
		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(scroll, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::closeDialog);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosed(final WindowEvent e) {
				saveOptions();
			}
		});
		getRootPane().setDefaultButton(closeButton);
		pack();
		setLocationRelativeTo(parent);
	}

	private void refresh() {
		catalog.refresh();
		model.reload(catalog.getDescriptors(score));
	}

	private void closeDialog() {
		saveOptions();
		dispose();
	}

	private void saveOptions() {
		try {
			context.getOptions().save();
		} catch (final IOException e) {
			LOGGER.warn("Could not save plugin manager options", e);
		}
	}

	public PluginCatalog getCatalog() {
		return catalog;
	}

	public JTable getTable() {
		return table;
	}

	public List<PluginDescriptor> getDescriptors() {
		final List<PluginDescriptor> result = new ArrayList<>();
		for (int i = 0; i < model.getRowCount(); i++) {
			result.add(catalog.getDescriptor((String) model.getValueAt(i, 0)));
		}
		return result;
	}

}
