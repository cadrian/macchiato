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

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Staff;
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

	private final InstrumentPanel instrumentPanel;

	private boolean ok;

	public StaffPropertiesDialog(final Window parent, final Staff staff, final List<String> groupNames,
			final List<String> midiDevices, final ApplicationContext context) {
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

		instrumentPanel = new InstrumentPanel(context);
		instrumentPanel.load(settings.getInstrument());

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
		return instrumentPanel;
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

		instrumentPanel.applyTo(settings.getInstrument());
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
