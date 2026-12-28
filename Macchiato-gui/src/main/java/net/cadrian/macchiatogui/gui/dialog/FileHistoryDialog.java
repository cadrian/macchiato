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
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import net.cadrian.macchiatogui.context.FileHistory;

public class FileHistoryDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private static final int FILENAME_COLUMN_WIDTH = 280;
	private static final int TYPE_COLUMN_WIDTH = 80;
	private static final int LOCATION_COLUMN_WIDTH = 600;

	private static final class HistoryTableModel extends AbstractTableModel {
		private static final long serialVersionUID = 1L;

		private static final String[] COLUMNS = { "Filename", "Type", "Location" };

		private List<Path> files;

		HistoryTableModel(final List<Path> files) {
			this.files = List.copyOf(files);
		}

		void setFiles(final List<Path> files) {
			this.files = List.copyOf(files);
			fireTableDataChanged();
		}

		Path getPath(final int row) {
			return files.get(row);
		}

		@Override
		public int getRowCount() {
			return files.size();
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
			final Path path = files.get(row);
			return switch (column) {
			case 0 -> filename(path);
			case 1 -> type(path);
			case 2 -> location(path);
			default -> "";
			};
		}
	}

	private final FileHistory history;
	private final Runnable onHistoryChanged;
	private final HistoryTableModel model;
	private final JTable table;
	private final JButton openButton;
	private final JButton clearSelectedButton;
	private final JButton clearAllButton;
	private Path selectedPath;

	public FileHistoryDialog(final Window parent, final FileHistory history, final Runnable onHistoryChanged) {
		super(parent, "File History", ModalityType.APPLICATION_MODAL);
		this.history = history;
		this.onHistoryChanged = onHistoryChanged != null ? onHistoryChanged : () -> {
			// no-op
		};

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		setSize(620, 400);
		setLocationRelativeTo(parent);

		model = new HistoryTableModel(history.getFiles());
		table = new JTable(model);
		table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
		table.setFillsViewportHeight(true);
		table.getColumnModel().getColumn(0).setPreferredWidth(FILENAME_COLUMN_WIDTH);
		table.getColumnModel().getColumn(1).setPreferredWidth(TYPE_COLUMN_WIDTH);
		table.getColumnModel().getColumn(2).setPreferredWidth(LOCATION_COLUMN_WIDTH);
		final DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
		headerRenderer.setHorizontalAlignment(SwingConstants.LEFT);
		table.getTableHeader().setDefaultRenderer(headerRenderer);
		table.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				updateButtons();
			}
		});
		table.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(final MouseEvent e) {
				if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
					openSelected();
				}
			}
		});
		final String openActionKey = "macchiato.fileHistory.open";
		table.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), openActionKey);
		table.getActionMap().put(openActionKey, new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(final ActionEvent e) {
				openSelected();
			}
		});

		final JScrollPane scroll = new JScrollPane(table);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
		scroll.setPreferredSize(new Dimension(580, 280));

		openButton = new JButton("Open");
		openButton.addActionListener(e -> openSelected());
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> cancel());
		clearSelectedButton = new JButton("Clear Selected");
		clearSelectedButton.addActionListener(e -> clearSelected());
		clearAllButton = new JButton("Clear All");
		clearAllButton.addActionListener(e -> clearAll());

		final JToolBar buttons = DialogSupport.createButtonBar(clearSelectedButton, clearAllButton,
				new JToolBar.Separator(), openButton, cancelButton);

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(scroll, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		setContentPane(content);

		DialogSupport.bindEscapeToCancel(this, this::cancel);
		getRootPane().setDefaultButton(openButton);
		updateButtons();
	}

	public Optional<Path> showDialog() {
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return Optional.ofNullable(selectedPath);
	}

	private void openSelected() {
		final int row = table.getSelectedRow();
		if (row < 0) {
			return;
		}
		selectedPath = model.getPath(row);
		dispose();
	}

	private void cancel() {
		selectedPath = null;
		dispose();
	}

	private void clearSelected() {
		final int[] rows = table.getSelectedRows();
		if (rows.length == 0) {
			return;
		}
		final List<Path> paths = new ArrayList<>();
		for (final int row : rows) {
			paths.add(model.getPath(row));
		}
		if (history.remove(paths)) {
			onHistoryChanged.run();
			refresh();
		}
	}

	private void clearAll() {
		if (history.clear()) {
			onHistoryChanged.run();
			refresh();
		}
	}

	private void refresh() {
		model.setFiles(history.getFiles());
		table.clearSelection();
		updateButtons();
	}

	private void updateButtons() {
		final boolean hasSelection = table.getSelectedRow() >= 0;
		openButton.setEnabled(hasSelection);
		clearSelectedButton.setEnabled(hasSelection);
		clearAllButton.setEnabled(model.getRowCount() > 0);
	}

	static String filename(final Path path) {
		final Path name = path.getFileName();
		if (name == null) {
			return "";
		}
		final String result = name.toString();
		final int dot = result.lastIndexOf('.');
		return dot > 0 ? result.substring(0, dot) : result;
	}

	static String type(final Path path) {
		final Path name = path.getFileName();
		if (name == null) {
			return "";
		}
		final String result = name.toString();
		final int dot = result.lastIndexOf('.');
		return dot >= 0 && dot < result.length() - 1 ? result.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
	}

	static String location(final Path path) {
		final Path parent = path.getParent();
		return parent == null ? "" : parent.toString();
	}

}
