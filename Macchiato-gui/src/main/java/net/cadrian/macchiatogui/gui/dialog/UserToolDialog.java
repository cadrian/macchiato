/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.script.tool.UserToolDescriptor;
import net.cadrian.macchiatogui.script.tool.UserToolRuntime;

/**
 * Tools > User Tool chooser listing embedded plugin actions, standalone Lua
 * user tools, and console tools.
 */
public class UserToolDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final ApplicationContext context;
	private final DefaultListModel<UserToolDescriptor> model = new DefaultListModel<>();
	private final JList<UserToolDescriptor> list = new JList<>(model);
	private final JLabel details = new JLabel(" ");
	private UserToolDescriptor selected;

	public UserToolDialog(final Window parent, final ApplicationContext context) {
		super(parent, "User Tool", ModalityType.APPLICATION_MODAL);
		this.context = context;
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		list.setCellRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public java.awt.Component getListCellRendererComponent(final JList<?> l, final Object value, final int index,
					final boolean isSelected, final boolean cellHasFocus) {
				final String text = value == null ? "" : value.toString();
				return super.getListCellRendererComponent(l, text, index, isSelected, cellHasFocus);
			}
		});
		list.addListSelectionListener(e -> updateDetails());
		final JScrollPane scroll = new JScrollPane(list);
		scroll.setPreferredSize(new Dimension(640, 300));
		final JButton refreshButton = new JButton("Refresh");
		refreshButton.addActionListener(e -> refresh());
		final JButton runButton = new JButton("Run");
		runButton.addActionListener(e -> {
			final UserToolDescriptor descriptor = list.getSelectedValue();
			if (descriptor != null) {
				selected = descriptor;
				dispose();
			}
		});
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> dispose());
		final JToolBar buttons = DialogSupport.createButtonBar(refreshButton, runButton, cancelButton);
		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(scroll, BorderLayout.CENTER);
		final JPanel south = new JPanel(new BorderLayout(0, 4));
		south.add(details, BorderLayout.CENTER);
		south.add(buttons, BorderLayout.SOUTH);
		content.add(south, BorderLayout.SOUTH);
		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::dispose);
		list.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(final java.awt.event.MouseEvent e) {
				if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
					selected = list.getSelectedValue();
					dispose();
				}
			}
		});
		getRootPane().setDefaultButton(runButton);
		refresh();
		pack();
		setLocationRelativeTo(parent);
	}

	private void refresh() {
		model.clear();
		final UserToolRuntime runtime = context.getUserToolRuntime();
		final List<UserToolDescriptor> descriptors = runtime.discover(context.getPluginCatalog(), context);
		for (final UserToolDescriptor descriptor : descriptors) {
			if (isEnabled(descriptor)) {
				model.addElement(descriptor);
			}
		}
		if (!model.isEmpty()) {
			list.setSelectedIndex(0);
		}
		updateDetails();
	}

	private boolean isEnabled(final UserToolDescriptor descriptor) {
		final String key = descriptor.getKind() == UserToolDescriptor.Kind.EMBEDDED ? descriptor.getPluginType()
				: descriptor.getToolKey();
		return !Boolean.FALSE.equals(context.getOptions().getPluginEnabled(key));
	}

	private void updateDetails() {
		final UserToolDescriptor descriptor = list.getSelectedValue();
		if (descriptor == null) {
			details.setText("No user tools found in configured plugin folders.");
			return;
		}
		details.setText("<html><b>" + descriptor.getAction() + "</b> [" + descriptor.getMode() + "] — "
				+ descriptor.getScriptPath() + "</html>");
	}

	public UserToolDescriptor showDialog() {
		setVisible(true);
		return selected;
	}

	public UserToolDescriptor getSelectedDescriptor() {
		return selected;
	}
}
