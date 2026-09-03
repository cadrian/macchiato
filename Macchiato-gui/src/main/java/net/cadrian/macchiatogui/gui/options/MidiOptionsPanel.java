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
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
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

		// TODO play options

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
