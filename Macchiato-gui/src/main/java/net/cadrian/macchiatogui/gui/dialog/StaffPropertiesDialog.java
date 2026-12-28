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
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StaffSettings;

public class StaffPropertiesDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final StaffSettings settings;

	private final JTextField staffNameField = new JTextField();
	private final JTextField staffLabelField = new JTextField();
	private final JTextField staffLabelAbbrField = new JTextField();
	private final JComboBox<String> groupCombo;
	private final JComboBox<LabeledValue<EndingBar>> endingBarCombo;

	private final JSpinner upperBoundary;
	private final JSpinner lowerBoundary;
	private final JSpinner staffLines;
	private final ColorSwatchCombo colorCombo = new ColorSwatchCombo();
	private final JCheckBox orchestralBracket = new JCheckBox("Orchestral Bracket");
	private final JCheckBox grandStaffBrace = new JCheckBox("Grand Staff Brace");
	private final JCheckBox barsConnected = new JCheckBox("Bars Connected");
	private final JCheckBox layerWithNext = new JCheckBox("Layer with Next Staff");
	private final JCheckBox layeredLowerVoiceDotPlacement = new JCheckBox("Layered Lower Voice Dot Placement");

	private final JSpinner channelVolume;
	private final JCheckBox muted = new JCheckBox("Muted");
	private final JSpinner stereoPan;
	private final JComboBox<String> playbackDevice;
	private final JSpinner channel;

	private final JTextField instrumentNameField = new JTextField();
	private final JButton predefinedInstrumentsButton = new JButton("Predefined instruments…");
	private final JCheckBox sendPatch = new JCheckBox("Send Patch");
	private final JSpinner patch;
	private final JCheckBox sendBankSelect = new JCheckBox("Send Bank Select");
	private final JSpinner bankMSB;
	private final JSpinner bankLSB;
	private final Map<Dynamics, JSpinner> dynVel = new EnumMap<>(Dynamics.class);
	private final JSpinner transposition;
	private final JCheckBox pitchBendRangeEnabled = new JCheckBox("Set Pitch Bend Range");
	private final JSpinner pitchBendRange;

	private boolean ok;

	public StaffPropertiesDialog(final Window parent, final Staff staff, final List<String> groupNames,
			final List<String> midiDevices) {
		super(parent, "Staff Properties", ModalityType.APPLICATION_MODAL);
		settings = new StaffSettings(staff);

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		staffNameField.setText(text(settings.getName()));
		staffLabelField.setText(text(settings.getLabel()));
		staffLabelAbbrField.setText(text(settings.getLabelAbbr()));
		groupCombo = createEditableCombo(groupNames, settings.getGroup());
		endingBarCombo = DialogSupport.enumCombo(EndingBar.values(), EndingBar::getLabel);
		DialogSupport.select(endingBarCombo, settings.getProperties().getEndingBar() == null ? EndingBar.SECTION_CLOSE
				: settings.getProperties().getEndingBar());

		final StaffProperties properties = settings.getProperties();
		upperBoundary = DialogSupport.intSpinner(properties.getBoundaryTop(), -1000, 1000, 1);
		lowerBoundary = DialogSupport.intSpinner(properties.getBoundaryBottom(), -1000, 1000, 1);
		final int configuredLines = properties.getLines();
		final int initialLines = configuredLines <= 0 ? 5 : Math.min(6, Math.max(1, configuredLines));
		staffLines = DialogSupport.intSpinner(initialLines, 1, 6, 1);
		colorCombo.selectColor(properties.getColor());
		orchestralBracket.setSelected(properties.getWithNextStaff().isBracket());
		grandStaffBrace.setSelected(properties.getWithNextStaff().isBrace());
		barsConnected.setSelected(properties.getWithNextStaff().isConnectBars());
		layerWithNext.setSelected(properties.getWithNextStaff().isLayer());
		layeredLowerVoiceDotPlacement.setSelected(properties.isLayeredLowerVoiceDotPlacement());

		channelVolume = DialogSupport.intSpinner(properties.getVolume(), 0, 127, 1);
		muted.setSelected(properties.isMuted());
		stereoPan = DialogSupport.intSpinner(properties.getStereoPan(), 0, 127, 1);
		playbackDevice = createDeviceCombo(midiDevices, properties.getDevice());
		channel = DialogSupport.intSpinner(properties.getChannel(), 0, 16, 1);

		final StaffInstrument instrument = settings.getInstrument();
		instrumentNameField.setText(text(instrument.getName()));
		predefinedInstrumentsButton.setEnabled(false);
		predefinedInstrumentsButton.setToolTipText("Predefined instrument selection is not available yet");
		sendPatch.setSelected(instrument.isSendPatch());
		patch = DialogSupport.intSpinner(instrument.getPatch(), 0, 127, 1);
		sendBankSelect.setSelected(instrument.isSendBankSelect());
		bankMSB = DialogSupport.intSpinner(instrument.getBankMSB(), 0, 127, 1);
		bankLSB = DialogSupport.intSpinner(instrument.getBankLSB(), 0, 127, 1);
		for (final Dynamics dynamics : Dynamics.values()) {
			dynVel.put(dynamics, DialogSupport.intSpinner(instrument.getDynVel(dynamics), 0, 127, 1));
		}
		transposition = DialogSupport.intSpinner(instrument.getTransposition(), -1000, 1000, 1);
		pitchBendRangeEnabled.setSelected(instrument.isPitchBendRangeEnabled());
		pitchBendRange = DialogSupport.intSpinner(instrument.getPitchBendRange(), 0, 127, 1);
		pitchBendRange.setEnabled(pitchBendRangeEnabled.isSelected());
		pitchBendRangeEnabled.addActionListener(e -> pitchBendRange.setEnabled(pitchBendRangeEnabled.isSelected()));

		final JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("General", createGeneralPanel());
		tabs.addTab("Visual", createVisualPanel());
		tabs.addTab("Midi", createMidiPanel());
		tabs.addTab("Instrument", createInstrumentPanel());

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			ok = true;
			dispose();
		});
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> cancel());

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(tabs, BorderLayout.CENTER);
		content.add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);
		setContentPane(content);

		DialogSupport.bindEscapeToCancel(this, this::cancel);
		getRootPane().setDefaultButton(okButton);
	}

	private JPanel createGeneralPanel() {
		final FormPanel form = new FormPanel();
		form.addRow("Staff Name", staffNameField);
		form.addRow("Staff Label", staffLabelField);
		form.addRow("Abbreviated", staffLabelAbbrField);
		form.addRow("Group", groupCombo);
		form.addRow("Ending Bar", endingBarCombo);
		return form;
	}

	private JPanel createVisualPanel() {
		final FormPanel left = new FormPanel();
		left.addRow("Upper Boundary", upperBoundary);
		left.addRow("Lower Boundary", lowerBoundary);
		left.addRow("Staff Lines", staffLines);
		left.addRow("Color", colorCombo);

		final JPanel connections = new JPanel();
		connections.setLayout(new BoxLayout(connections, BoxLayout.Y_AXIS));
		connections.setBorder(BorderFactory.createTitledBorder("System Connections to Next Staff"));
		for (final JCheckBox box : new JCheckBox[] { orchestralBracket, grandStaffBrace, barsConnected,
				layerWithNext }) {
			box.setAlignmentX(LEFT_ALIGNMENT);
			connections.add(box);
		}

		final JPanel right = new JPanel(new BorderLayout(0, 8));
		right.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		right.add(connections, BorderLayout.NORTH);
		layeredLowerVoiceDotPlacement.setAlignmentX(LEFT_ALIGNMENT);
		right.add(layeredLowerVoiceDotPlacement, BorderLayout.CENTER);

		final JPanel panel = new JPanel(new BorderLayout(16, 0));
		panel.add(left, BorderLayout.WEST);
		panel.add(right, BorderLayout.CENTER);
		return panel;
	}

	private JPanel createMidiPanel() {
		final FormPanel form = new FormPanel();
		form.addRow("Channel Volume", channelVolume);
		form.addWide(muted);
		form.addRow("Stereo Pan", stereoPan);
		form.addRow("Play back device", playbackDevice);
		form.addRow("Channel", channel);
		return form;
	}

	private JPanel createInstrumentPanel() {
		final JPanel namePanel = new JPanel(new BorderLayout(8, 0));
		namePanel.add(new JLabel("Name:"), BorderLayout.WEST);
		namePanel.add(instrumentNameField, BorderLayout.CENTER);
		namePanel.add(predefinedInstrumentsButton, BorderLayout.EAST);

		final JPanel patchPanel = new JPanel(new GridBagLayout());
		patchPanel.setBorder(BorderFactory.createTitledBorder("MIDI Patch Instructions"));
		final GridBagConstraints patchConstraints = new GridBagConstraints();
		patchConstraints.anchor = GridBagConstraints.WEST;
		patchConstraints.insets = new Insets(2, 4, 2, 4);
		patchConstraints.gridy = 0;
		patchPanel.add(sendPatch, patchConstraints);
		patchConstraints.gridx = 1;
		patchPanel.add(patch, patchConstraints);
		patchConstraints.gridx = 2;
		patchPanel.add(sendBankSelect, patchConstraints);
		patchConstraints.gridx = 3;
		patchPanel.add(new JLabel("MSB"), patchConstraints);
		patchConstraints.gridx = 4;
		patchPanel.add(bankMSB, patchConstraints);
		patchConstraints.gridx = 5;
		patchPanel.add(new JLabel("LSB"), patchConstraints);
		patchConstraints.gridx = 6;
		patchPanel.add(bankLSB, patchConstraints);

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

		final JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		panel.add(namePanel);
		panel.add(patchPanel);
		panel.add(bottom);
		return panel;
	}

	private static JComboBox<String> createEditableCombo(final List<String> values, final String current) {
		final Set<String> items = new LinkedHashSet<>();
		if (values != null) {
			for (final String value : values) {
				if (value != null && !value.isBlank()) {
					items.add(value);
				}
			}
		}
		if (current != null && !current.isBlank()) {
			items.add(current);
		}
		final JComboBox<String> result = new JComboBox<>(items.toArray(String[]::new));
		result.setEditable(true);
		result.setSelectedItem(current == null ? "" : current);
		return result;
	}

	private static JComboBox<String> createDeviceCombo(final List<String> midiDevices, final int currentDevice) {
		final List<String> items = new ArrayList<>();
		if (midiDevices != null) {
			for (final String device : midiDevices) {
				if (device != null && !device.isBlank()) {
					items.add(device);
				}
			}
		}
		while (items.size() <= currentDevice) {
			items.add("Device " + (items.size() + 1));
		}
		if (items.isEmpty()) {
			items.add("Device 1");
		}
		final JComboBox<String> result = new JComboBox<>(items.toArray(String[]::new));
		result.setSelectedIndex(Math.max(0, Math.min(currentDevice, items.size() - 1)));
		return result;
	}

	private void cancel() {
		ok = false;
		dispose();
	}

	public boolean showDialog() {
		pack();
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return ok;
	}

	public StaffSettings getSettings() {
		settings.setName(textOrNull(staffNameField));
		settings.setLabel(textOrNull(staffLabelField));
		settings.setLabelAbbr(textOrNull(staffLabelAbbrField));
		settings.setGroup(selectedGroup());

		final StaffProperties properties = settings.getProperties();
		properties.setEndingBar(DialogSupport.selected(endingBarCombo));
		properties.setBoundaryTop(intValue(upperBoundary));
		properties.setBoundaryBottom(intValue(lowerBoundary));
		properties.setLines(intValue(staffLines));
		properties.setColor(colorCombo.getColor());
		properties.getWithNextStaff().setBracket(orchestralBracket.isSelected());
		properties.getWithNextStaff().setBrace(grandStaffBrace.isSelected());
		properties.getWithNextStaff().setConnectBars(barsConnected.isSelected());
		properties.getWithNextStaff().setLayer(layerWithNext.isSelected());
		properties.setLayeredLowerVoiceDotPlacement(layeredLowerVoiceDotPlacement.isSelected());
		properties.setVolume(intValue(channelVolume));
		properties.setMuted(muted.isSelected());
		properties.setStereoPan(intValue(stereoPan));
		properties.setDevice(Math.max(0, playbackDevice.getSelectedIndex()));
		properties.setChannel(intValue(channel));

		final StaffInstrument instrument = settings.getInstrument();
		instrument.setName(textOrNull(instrumentNameField));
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
		return settings;
	}

	private String selectedGroup() {
		final Object item = groupCombo.getEditor().getItem();
		final String value = item == null ? null : item.toString().trim();
		return value == null || value.isEmpty() ? null : value;
	}

	private static String text(final String value) {
		return value == null ? "" : value;
	}

	private static String textOrNull(final JTextField field) {
		final String value = field.getText().trim();
		return value.isEmpty() ? null : value;
	}

	private static int intValue(final JSpinner spinner) {
		return ((Number) spinner.getValue()).intValue();
	}

}
