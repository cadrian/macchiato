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
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.instrument.InstrumentDefinition;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;

/**
 * Shared Instrument editor used by Staff Properties and the standalone
 * Instrument Change dialog.
 */
public class InstrumentPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final Logger LOGGER = LoggerFactory.getLogger(InstrumentPanel.class);

	private final ApplicationContext context;
	private final DefaultMutableTreeNode treeRoot = new DefaultMutableTreeNode("Predefined Instruments");
	private final JTree tree = new JTree(treeRoot);

	private final JTextField instrumentNameField = new JTextField();
	private final JCheckBox sendPatch = new JCheckBox("Send Patch");
	private final JSpinner patch;
	private final JCheckBox sendBankSelect = new JCheckBox("Send Bank Select");
	private final JSpinner bankMSB;
	private final JSpinner bankLSB;
	private final Map<Dynamics, JSpinner> dynVel = new EnumMap<>(Dynamics.class);
	private final JSpinner transposition;
	private final JCheckBox pitchBendRangeEnabled = new JCheckBox("Set Pitch Bend Range");
	private final JSpinner pitchBendRange;

	public InstrumentPanel(final ApplicationContext context) {
		this.context = context;

		patch = DialogSupport.intSpinner(0, 0, 127, 1);
		bankMSB = DialogSupport.intSpinner(0, 0, 127, 1);
		bankLSB = DialogSupport.intSpinner(0, 0, 127, 1);
		for (final Dynamics dynamics : Dynamics.values()) {
			dynVel.put(dynamics, DialogSupport.intSpinner(0, 0, 127, 1));
		}
		transposition = DialogSupport.intSpinner(0, -1000, 1000, 1);
		pitchBendRange = DialogSupport.intSpinner(0, 0, 127, 1);
		pitchBendRange.setEnabled(pitchBendRangeEnabled.isSelected());
		pitchBendRangeEnabled.addActionListener(e -> pitchBendRange.setEnabled(pitchBendRangeEnabled.isSelected()));

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		add(createPredefinedPanel());
		add(createNamePanel());
		add(createPatchPanel());

		final JPanel dynPanel = new JPanel(new GridBagLayout());
		dynPanel.setBorder(BorderFactory.createTitledBorder("Default Dynamic Velocities"));
		final GridBagConstraints dynConstraints = new GridBagConstraints();
		dynConstraints.anchor = GridBagConstraints.WEST;
		dynConstraints.insets = new Insets(2, 4, 2, 8);
		for (final Dynamics dynamics : Dynamics.values()) {
			final int index = dynamics.ordinal();
			final int row = index % 4;
			final int column = index < 4 ? 0 : 2;
			dynConstraints.gridx = column;
			dynConstraints.gridy = row;
			dynPanel.add(new JLabel(dynamics.getLabel()), dynConstraints);
			dynConstraints.gridx = column + 1;
			dynPanel.add(dynVel.get(dynamics), dynConstraints);
		}

		final JPanel pitchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		pitchPanel.add(pitchBendRangeEnabled);
		pitchPanel.add(Box.createHorizontalStrut(8));
		pitchPanel.add(pitchBendRange);
		final FormPanel right = new FormPanel();
		right.addRow("Transposition", transposition);
		right.addWide(pitchPanel);

		final JPanel bottom = new JPanel(new BorderLayout(16, 0));
		bottom.add(dynPanel, BorderLayout.WEST);
		bottom.add(right, BorderLayout.CENTER);
		add(bottom);

		rebuildTree();
	}

	private JPanel createPredefinedPanel() {
		final JPanel panel = new JPanel(new BorderLayout(4, 4));
		panel.setBorder(BorderFactory.createTitledBorder("Predefined Instruments"));
		tree.setRootVisible(false);
		tree.setShowsRootHandles(true);
		tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
		tree.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(final java.awt.event.MouseEvent e) {
				if (e.getClickCount() == 2) {
					applySelectedDefinition();
				}
			}
		});
		final JScrollPane scroll = new JScrollPane(tree);
		scroll.setPreferredSize(new Dimension(320, 120));
		panel.add(scroll, BorderLayout.CENTER);
		final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		final JButton changeListButton = new JButton("Change List…");
		changeListButton.addActionListener(e -> changeList());
		buttons.add(changeListButton);
		panel.add(buttons, BorderLayout.SOUTH);
		return panel;
	}

	private void changeList() {
		final JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle("Select Instrument List");
		chooser.setFileFilter(new FileNameExtensionFilter("NoteWorthy Composer instrument trees (*.nwcitree)",
				"nwcitree"));
		final Path folder = context.getOptions().getInstrumentTreeFolder();
		if (folder != null) {
			if (!Files.isDirectory(folder)) {
				try {
					Files.createDirectories(folder);
				} catch (final IOException e) {
					LOGGER.warn("Could not create instrument tree folder {}", folder, e);
				}
			}
			if (Files.isDirectory(folder)) {
				chooser.setCurrentDirectory(folder.toFile());
			}
		}
		final Path active = context.getOptions().getInstrumentTreeFile();
		if (folder != null && active != null && Files.isRegularFile(active)
				&& active.toAbsolutePath().normalize().getParent().equals(folder.toAbsolutePath().normalize())) {
			chooser.setSelectedFile(active.toFile());
		}
		if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		context.getOptions().setInstrumentTreeFile(chooser.getSelectedFile().getAbsolutePath());
		try {
			context.getOptions().save();
		} catch (final IOException e) {
			LOGGER.error("Could not save active instrument tree", e);
			JOptionPane.showMessageDialog(this, "Could not save options: " + e.getMessage(), "Error",
					JOptionPane.ERROR_MESSAGE);
		}
		context.reloadInstrumentLibrary();
		rebuildTree();
	}

	private JPanel createNamePanel() {
		final JPanel panel = new JPanel(new BorderLayout(8, 0));
		panel.add(new JLabel("Name:"), BorderLayout.WEST);
		panel.add(instrumentNameField, BorderLayout.CENTER);
		panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
		return panel;
	}

	private JPanel createPatchPanel() {
		final JPanel panel = new JPanel(new GridBagLayout());
		panel.setBorder(BorderFactory.createTitledBorder("MIDI Patch Instructions"));
		final GridBagConstraints constraints = new GridBagConstraints();
		constraints.anchor = GridBagConstraints.WEST;
		constraints.insets = new Insets(2, 4, 2, 4);
		constraints.gridy = 0;
		panel.add(sendPatch, constraints);
		constraints.gridx = 1;
		panel.add(patch, constraints);
		constraints.gridx = 2;
		panel.add(sendBankSelect, constraints);
		constraints.gridx = 3;
		panel.add(new JLabel("MSB"), constraints);
		constraints.gridx = 4;
		panel.add(bankMSB, constraints);
		constraints.gridx = 5;
		panel.add(new JLabel("LSB"), constraints);
		constraints.gridx = 6;
		panel.add(bankLSB, constraints);
		return panel;
	}

	private void rebuildTree() {
		treeRoot.removeAllChildren();
		final Map<String, DefaultMutableTreeNode> branchNodes = new HashMap<>();
		for (final InstrumentDefinition definition : context.getInstrumentLibrary().getDefinitions()) {
			final DefaultMutableTreeNode parent = branchNode(definition.branch(), branchNodes);
			parent.add(new DefaultMutableTreeNode(definition));
		}
		tree.setModel(new DefaultTreeModel(treeRoot));
		for (int i = 0; i < tree.getRowCount(); i++) {
			tree.expandRow(i);
		}
	}

	private DefaultMutableTreeNode branchNode(final String branch, final Map<String, DefaultMutableTreeNode> nodes) {
		if (branch == null || branch.isEmpty()) {
			return treeRoot;
		}
		final DefaultMutableTreeNode existing = nodes.get(branch);
		if (existing != null) {
			return existing;
		}
		final int separator = branch.lastIndexOf('\\');
		final DefaultMutableTreeNode parent = separator > 0
				? branchNode(branch.substring(0, separator), nodes)
				: treeRoot;
		final String segment = separator > 0 ? branch.substring(separator + 1) : branch;
		final DefaultMutableTreeNode node = new DefaultMutableTreeNode(segment);
		parent.add(node);
		nodes.put(branch, node);
		return node;
	}

	private InstrumentDefinition selectedDefinition() {
		final TreePath path = tree.getSelectionPath();
		if (path == null) {
			return null;
		}
		final Object last = path.getLastPathComponent();
		if (last instanceof DefaultMutableTreeNode node
				&& node.getUserObject() instanceof InstrumentDefinition definition) {
			return definition;
		}
		return null;
	}

	private void applySelectedDefinition() {
		final InstrumentDefinition definition = selectedDefinition();
		if (definition != null) {
			applyDefinition(definition);
		}
	}

	public void applyDefinition(final InstrumentDefinition definition) {
		if (definition == null) {
			return;
		}
		final StaffInstrument temporary = new StaffInstrument();
		definition.applyTo(temporary);
		load(temporary);
	}

	public void load(final StaffInstrument instrument) {
		instrumentNameField.setText(text(instrument.getName()));
		sendPatch.setSelected(instrument.isSendPatch());
		patch.setValue(instrument.getPatch());
		sendBankSelect.setSelected(instrument.isSendBankSelect());
		bankMSB.setValue(instrument.getBankMSB());
		bankLSB.setValue(instrument.getBankLSB());
		for (final Dynamics dynamics : Dynamics.values()) {
			dynVel.get(dynamics).setValue(instrument.getDynVel(dynamics));
		}
		transposition.setValue(instrument.getTransposition());
		pitchBendRangeEnabled.setSelected(instrument.isPitchBendRangeEnabled());
		pitchBendRange.setValue(instrument.getPitchBendRange());
		pitchBendRange.setEnabled(pitchBendRangeEnabled.isSelected());
	}

	public void load(final InstrumentChange instrumentChange) {
		load(instrumentChange.getInstrument());
	}

	public void applyTo(final StaffInstrument instrument) {
		instrument.setName(textOrNull());
		instrument.setSendPatch(sendPatch.isSelected());
		instrument.setPatch(intValue(patch));
		instrument.setSendBankSelect(sendBankSelect.isSelected());
		instrument.setBankMSB(intValue(bankMSB));
		instrument.setBankLSB(intValue(bankLSB));
		for (final Dynamics dynamics : Dynamics.values()) {
			instrument.setDynVel(dynamics, intValue(dynVel.get(dynamics)));
		}
		instrument.setTransposition(intValue(transposition));
		instrument.setPitchBendRangeEnabled(pitchBendRangeEnabled.isSelected());
		instrument.setPitchBendRange(intValue(pitchBendRange));
	}

	public void applyTo(final InstrumentChange instrumentChange) {
		applyTo(instrumentChange.getInstrument());
	}

	private String textOrNull() {
		final String value = instrumentNameField.getText().trim();
		return value.isEmpty() ? null : value;
	}

	private static String text(final String value) {
		return value == null ? "" : value;
	}

	private static int intValue(final JSpinner spinner) {
		return ((Number) spinner.getValue()).intValue();
	}

}
