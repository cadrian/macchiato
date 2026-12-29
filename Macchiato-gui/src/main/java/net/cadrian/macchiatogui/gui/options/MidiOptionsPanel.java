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
package net.cadrian.macchiatogui.gui.options;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Collections;
import java.util.Vector;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.context.PlayFrom;
import net.cadrian.macchiatogui.midi.MidiPortInfo;

class MidiOptionsPanel extends AbstractOptionsPanel {

	private static final long serialVersionUID = -8652674287584258602L;

	private static final Logger LOGGER = LoggerFactory.getLogger(MidiOptionsPanel.class);

	private static final class MidiDeviceName implements Comparable<MidiDeviceName> {
		private final MidiPortInfo info;

		MidiDeviceName(final MidiPortInfo info) {
			this.info = info;
		}

		@Override
		public String toString() {
			return info.name();
		}

		@Override
		public int compareTo(final MidiDeviceName o) {
			return String.CASE_INSENSITIVE_ORDER.compare(toString(), o.toString());
		}
	}

	// Sorted by device name
	private final Vector<MidiDeviceName> availableDevices = new Vector<>();
	// NEVER sorted, as the insertion index is meaningful for playback
	private final Vector<MidiDeviceName> usedDevices = new Vector<>();

	private final JList<MidiDeviceName> availableList;
	private final JList<MidiDeviceName> usedList;

	private final JSpinner startCountdown;
	private final JCheckBox showCountdown;
	private final JCheckBox playNotesOnEntry;
	private final JComboBox<PlayFrom> playFrom;
	private final JComboBox<MidiPortUsage> portUsage;

	MidiOptionsPanel(final ApplicationContext context) {
		super(context);

		// Use GridBagLayout for rock-solid explicit structural resizing
		setLayout(new GridBagLayout());
		final GridBagConstraints gbc = new GridBagConstraints();

		setBorder(new EmptyBorder(12, 12, 12, 12)); // Generous outer padding

		for (final MidiPortInfo info : context.getMidiDriver().listOutputPorts()) {
			availableDevices.add(new MidiDeviceName(info));
		}
		Collections.sort(availableDevices);

		final JPanel availablePanel = new JPanel(new BorderLayout());
		final JLabel availableTitle = new JLabel("Available play devices:");
		availablePanel.add(availableTitle, BorderLayout.NORTH);

		availableList = new JList<>(availableDevices);
		availableList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		final JScrollPane availableDevicesScrollPane = new JScrollPane(availableList,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		availablePanel.add(availableDevicesScrollPane, BorderLayout.CENTER);

		final JPanel usedPanel = new JPanel(new BorderLayout());
		final JLabel usedTitle = new JLabel("Devices used by play back:");
		usedPanel.add(usedTitle, BorderLayout.NORTH);

		usedList = new JList<>(usedDevices);
		usedList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		final JScrollPane usedDevicesScrollPane = new JScrollPane(usedList,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		usedPanel.add(usedDevicesScrollPane, BorderLayout.CENTER);

		final JButton addDevice = new JButton("--->>");
		final JButton removeDevice = new JButton("<<---");
		final JPanel deviceButtons = new JPanel(new GridBagLayout());
		gbc.gridx = 0; // Une seule colonne
		gbc.gridy = GridBagConstraints.RELATIVE; // Empilement vertical automatique
		gbc.insets = new Insets(10, 0, 10, 0); // Espacement vertical entre les boutons (10px haut/bas)
		gbc.anchor = GridBagConstraints.CENTER;
		deviceButtons.add(addDevice, gbc);
		deviceButtons.add(removeDevice, gbc);

		addDevice.addActionListener(e -> {
			final int index = availableList.getSelectedIndex();
			if (index != -1) {
				final MidiDeviceName mdn = availableDevices.remove(index);
				usedDevices.add(mdn);
				refreshDeviceLists();

				// Prepare save
				addOptionSaver((final ApplicationOptions options) -> {
					LOGGER.debug("Adding used device: {}", mdn.toString());
					options.setCollection(ApplicationOptions.USED_MIDI_DEVICES,
							usedDevices.stream().map(Object::toString).toList());
				});
			}
		});

		removeDevice.addActionListener(e -> {
			final int index = usedList.getSelectedIndex();
			if (index != -1) {
				final MidiDeviceName mdn = usedDevices.remove(index);
				availableDevices.add(mdn);
				refreshDeviceLists();

				// Prepare save
				addOptionSaver((final ApplicationOptions options) -> {
					LOGGER.debug("Removing used device: {}", mdn.toString());
					options.setCollection(ApplicationOptions.USED_MIDI_DEVICES,
							usedDevices.stream().map(Object::toString).toList());
				});
			}
		});

		// --- PLAY OPTIONS ---
		startCountdown = new JSpinner(new SpinnerNumberModel(Integer.valueOf(ApplicationOptions.DEFAULT_PLAY_START_COUNTDOWN),
				Integer.valueOf(0), null, Integer.valueOf(1)));
		startCountdown.setToolTipText(
				"Number of beats at the first tempo (0 disables the countdown).");
		showCountdown = new JCheckBox("Show countdown");
		showCountdown.setSelected(ApplicationOptions.DEFAULT_PLAY_SHOW_COUNTDOWN);
		showCountdown.setToolTipText("Show the animated countdown overlay while waiting to play.");
		playNotesOnEntry = new JCheckBox("Play notes on entry");
		playNotesOnEntry.setSelected(ApplicationOptions.DEFAULT_PLAY_NOTES_ON_ENTRY);
		playFrom = new JComboBox<>(PlayFrom.values());
		playFrom.setSelectedItem(ApplicationOptions.DEFAULT_PLAY_FROM);
		portUsage = new JComboBox<>(MidiPortUsage.values());
		portUsage.setSelectedItem(ApplicationOptions.DEFAULT_MIDI_PORT_USAGE);
		portUsage.addActionListener(e -> updateNotesOnEntryAvailability());

		final JPanel playOptions = new JPanel(new GridBagLayout());
		playOptions.setBorder(new TitledBorder("Play Options"));
		final GridBagConstraints pgbc = new GridBagConstraints();
		pgbc.insets = new Insets(4, 6, 4, 6);
		pgbc.anchor = GridBagConstraints.WEST;

		final JLabel countdownLabel = new JLabel("Start Countdown:");
		countdownLabel.setToolTipText(
				"Number of beats at the first tempo (0 disables the countdown).");
		final JLabel countdownUnit = new JLabel("ticks");
		countdownUnit.setToolTipText(
				"Countdown beats use the first Tempo in the score (default 60 BPM quarter).");

		// Row 1: countdown configuration.
		pgbc.gridx = 0;
		pgbc.gridy = 0;
		pgbc.anchor = GridBagConstraints.EAST;
		playOptions.add(countdownLabel, pgbc);
		pgbc.gridx = 1;
		pgbc.anchor = GridBagConstraints.WEST;
		playOptions.add(startCountdown, pgbc);
		pgbc.gridx = 2;
		playOptions.add(countdownUnit, pgbc);
		pgbc.gridx = 3;
		playOptions.add(showCountdown, pgbc);

		// Row 2: play / play notes on entry.
		pgbc.gridx = 0;
		pgbc.gridy = 1;
		pgbc.anchor = GridBagConstraints.EAST;
		playOptions.add(new JLabel("Play:"), pgbc);
		pgbc.gridx = 1;
		pgbc.gridwidth = 2;
		pgbc.anchor = GridBagConstraints.WEST;
		playOptions.add(playFrom, pgbc);
		pgbc.gridwidth = 1;
		pgbc.gridx = 3;
		playOptions.add(playNotesOnEntry, pgbc);

		// Row 3: port usage.
		pgbc.gridx = 0;
		pgbc.gridy = 2;
		pgbc.anchor = GridBagConstraints.EAST;
		playOptions.add(new JLabel("Port Usage:"), pgbc);
		pgbc.gridx = 1;
		pgbc.gridwidth = 2;
		pgbc.anchor = GridBagConstraints.WEST;
		playOptions.add(portUsage, pgbc);

		addOptionSaver((final ApplicationOptions options) -> {
			final MidiPortUsage usage = (MidiPortUsage) portUsage.getSelectedItem();
			options.setPlayStartCountdown((Integer) startCountdown.getValue());
			options.setPlayShowCountdown(showCountdown.isSelected());
			options.setPlayNotesOnEntry(
					usage != null && usage.allowsNotesOnEntry() && playNotesOnEntry.isSelected());
			options.setPlayFrom((PlayFrom) playFrom.getSelectedItem());
			options.setMidiPortUsage(usage);
		});

		// --- GRIDBAG CONNECTIONS ---

		// Attach the left panel
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.weightx = 1.0;
		gbc.weighty = 4.0;
		gbc.fill = GridBagConstraints.BOTH;
		gbc.insets = new Insets(0, 0, 0, 12); // Right margin spacing before buttons
		add(availablePanel, gbc);

		// Attach the add/remove device buttons
		gbc.gridx = 1;
		gbc.gridy = 0;
		gbc.weightx = 0.0;
		gbc.weighty = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		gbc.insets = new Insets(12, 12, 12, 12);
		add(deviceButtons, gbc);

		// Attach the right panel
		gbc.gridx = 2;
		gbc.gridy = 0;
		gbc.weightx = 1.0;
		gbc.weighty = 4.0;
		gbc.fill = GridBagConstraints.BOTH;
		gbc.anchor = GridBagConstraints.NORTHWEST;
		gbc.insets = new Insets(0, 0, 0, 0);
		add(usedPanel, gbc);

		// Attach the play options below the device lists
		gbc.gridx = 0;
		gbc.gridy = 1;
		gbc.gridwidth = 3;
		gbc.weightx = 1.0;
		gbc.weighty = 0.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(12, 0, 0, 0);
		add(playOptions, gbc);

		updateNotesOnEntryAvailability();
	}

	private void updateNotesOnEntryAvailability() {
		final MidiPortUsage usage = (MidiPortUsage) portUsage.getSelectedItem();
		final boolean allowed = usage != null && usage.allowsNotesOnEntry();
		playNotesOnEntry.setEnabled(allowed);
		if (!allowed) {
			playNotesOnEntry.setSelected(false);
		}
	}

	private void refreshDeviceLists() {
		Collections.sort(availableDevices);

		availableList.setListData(availableDevices);
		usedList.setListData(usedDevices);
		availableList.revalidate();
		usedList.revalidate();
		availableList.repaint();
		usedList.repaint();
	}

	@Override
	protected void loadOptions(final ApplicationOptions options) {
		startCountdown.setValue(options.getPlayStartCountdown());
		showCountdown.setSelected(options.isPlayShowCountdown());
		playFrom.setSelectedItem(options.getPlayFrom());
		portUsage.setSelectedItem(options.getMidiPortUsage());
		playNotesOnEntry.setSelected(options.isPlayNotesOnEntry());
		updateNotesOnEntryAvailability();
		final String[] devices = options.getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (devices != null) {
			for (final String device : devices) {
				for (int i = 0; i < availableDevices.size(); i++) {
					final MidiDeviceName d = availableDevices.get(i);
					if (d.toString().equalsIgnoreCase(device)) {
						availableDevices.remove(i);
						usedDevices.add(d);
						break;
					}
				}
			}

			refreshDeviceLists();
		}
	}

}
