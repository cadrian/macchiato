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
package net.cadrian.macchiatogui.midi.javax;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;

import net.cadrian.macchiatogui.midi.MidiDriver;
import net.cadrian.macchiatogui.midi.MidiInputDevice;
import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.midi.MidiPortInfo;

public class JavaxMidiDriver implements MidiDriver {

	@FunctionalInterface
	interface DeviceProvider {
		MidiDevice get(final MidiDevice.Info info) throws MidiUnavailableException;
	}

	private final DeviceProvider deviceProvider;
	private final MidiDevice.Info[] deviceInfos;

	public JavaxMidiDriver() {
		this(MidiSystem::getMidiDevice, null);
	}

	JavaxMidiDriver(final DeviceProvider deviceProvider, final MidiDevice.Info[] deviceInfos) {
		this.deviceProvider = deviceProvider;
		this.deviceInfos = deviceInfos;
	}

	@Override
	public List<MidiPortInfo> listInputPorts() {
		return listPorts(MidiPortInfo.PortType.INPUT);
	}

	@Override
	public List<MidiPortInfo> listOutputPorts() {
		return listPorts(MidiPortInfo.PortType.OUTPUT);
	}

	private List<MidiPortInfo> listPorts(final MidiPortInfo.PortType filterType) {
		final List<MidiPortInfo> ports = new ArrayList<>();
		final MidiDevice.Info[] infos = deviceInfos != null ? deviceInfos : MidiSystem.getMidiDeviceInfo();

		for (int i = 0; i < infos.length; i++) {
			final MidiDevice.Info info = infos[i];

			MidiDevice device = null;
			boolean wasOpen = false;
			try {
				device = deviceProvider.get(info);
				wasOpen = device.isOpen();
				final boolean isInput = device.getMaxTransmitters() != 0;
				final boolean isOutput = device.getMaxReceivers() != 0;

				if (filterType == MidiPortInfo.PortType.INPUT && isInput) {
					ports.add(createPortInfo(info, i, MidiPortInfo.PortType.INPUT));
				} else if (filterType == MidiPortInfo.PortType.OUTPUT && isOutput) {
					ports.add(createPortInfo(info, i, MidiPortInfo.PortType.OUTPUT));
				}
			} catch (final MidiUnavailableException e) {
				// Already locked by another app? (frequent with WinMM)
				// Just ignore it.
			} finally {
				if (device != null && !wasOpen) {
					device.close();
				}
			}
		}
		return ports;
	}

	private MidiPortInfo createPortInfo(final MidiDevice.Info info, final int index, final MidiPortInfo.PortType type) {
		// Genère un ID unique stable pour la session
		final String id = type.name().toLowerCase() + "_" + index + "_" + info.getName().replaceAll("\\s+", "_");
		return new MidiPortInfo(id, info.getName(), info.getVendor(), info.getDescription(), type, info);
	}

	@Override
	public MidiInputDevice openInput(final MidiPortInfo info) throws MidiUnavailableException {
		if (info.type() != MidiPortInfo.PortType.INPUT) {
			throw new IllegalArgumentException("Le port " + info.name() + " n'est pas un port d'entrée.");
		}
		final MidiDevice device = MidiSystem.getMidiDevice(info.rawInfo());
		if (!device.isOpen()) {
			device.open();
		}
		return new JavaxMidiInputDevice(device);
	}

	@Override
	public MidiOutputDevice openOutput(final MidiPortInfo info) throws MidiUnavailableException {
		if (info.type() != MidiPortInfo.PortType.OUTPUT) {
			throw new IllegalArgumentException("Le port " + info.name() + " n'est pas un port de sortie.");
		}
		final MidiDevice device = MidiSystem.getMidiDevice(info.rawInfo());
		if (!device.isOpen()) {
			device.open();
		}
		return new JavaxMidiOutputDevice(device);
	}

}
