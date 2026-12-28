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
package net.cadrian.macchiatogui.midi;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.sound.midi.MidiUnavailableException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.context.MidiPortUsage;
import net.cadrian.macchiatogui.midi.player.PlayerException;

/**
 * Owns MIDI output ports according to the configured port-usage policy.
 */
public final class MidiPortManager {

	private static final Logger LOGGER = LoggerFactory.getLogger(MidiPortManager.class);

	private final MidiDriver driver;
	private final ApplicationOptions options;
	private final List<MidiOutputDevice> openDevices = new ArrayList<>();
	private String[] openedNames = new String[0];
	private boolean windowActive = true;
	private boolean playbackActive;
	private boolean shutdown;

	public MidiPortManager(final MidiDriver driver, final ApplicationOptions options) {
		this.driver = driver;
		this.options = options;
	}

	public synchronized void setWindowActive(final boolean active) {
		windowActive = active;
		applyPolicy();
	}

	public synchronized void applyPolicy() {
		if (shouldOpen()) {
			try {
				ensureOpen(false);
			} catch (final PlayerException e) {
				LOGGER.warn("Could not open MIDI ports", e);
			}
		} else {
			closeOpenDevices();
		}
	}

	public synchronized List<MidiOutputDevice> acquirePlayback() throws PlayerException {
		if (shutdown) {
			throw new PlayerException("MIDI ports are shut down");
		}
		if (options.getMidiPortUsage() == MidiPortUsage.WHILE_ACTIVE && !windowActive) {
			throw new PlayerException("MIDI ports are not active");
		}
		playbackActive = true;
		try {
			ensureOpen(true);
		} catch (final PlayerException e) {
			playbackActive = false;
			throw e;
		}
		return List.copyOf(openDevices);
	}

	public synchronized void releasePlayback() {
		playbackActive = false;
		if (!shouldOpen()) {
			closeOpenDevices();
		}
	}

	public synchronized MidiOutputDevice getPreviewDevice(final int deviceIndex) {
		if (shutdown || !options.isPlayNotesOnEntry()) {
			return null;
		}
		if (!options.getMidiPortUsage().allowsNotesOnEntry()) {
			return null;
		}
		try {
			ensureOpen(false);
		} catch (final PlayerException e) {
			LOGGER.warn("Could not open MIDI preview device", e);
			return null;
		}
		if (deviceIndex < 0 || deviceIndex >= openDevices.size()) {
			return null;
		}
		return openDevices.get(deviceIndex);
	}

	public synchronized void shutdown() {
		shutdown = true;
		playbackActive = false;
		windowActive = false;
		closeOpenDevices();
	}

	public synchronized int getOpenDeviceCount() {
		int result = 0;
		for (final MidiOutputDevice device : openDevices) {
			if (device != null) {
				result++;
			}
		}
		return result;
	}

	private boolean shouldOpen() {
		if (shutdown) {
			return false;
		}
		final MidiPortUsage usage = options.getMidiPortUsage();
		return switch (usage) {
		case ALWAYS -> true;
		case WHILE_ACTIVE -> windowActive;
		case WHILE_PLAYING -> playbackActive;
		default -> false;
		};
	}

	private void ensureOpen(final boolean strict) throws PlayerException {
		final String[] desired = options.getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (desired == null || desired.length == 0) {
			closeOpenDevices();
			if (strict) {
				throw new PlayerException("No configured MIDI device");
			}
			return;
		}
		if (Arrays.equals(openedNames, desired)) {
			if (strict) {
				for (int i = 0; i < desired.length; i++) {
					if (openDevices.get(i) == null) {
						throw new PlayerException("Missing MIDI device " + desired[i]);
					}
				}
			}
			return;
		}
		closeOpenDevices();
		final List<MidiPortInfo> ports = driver.listOutputPorts();
		final List<MidiOutputDevice> devices = new ArrayList<>(desired.length);
		for (final String name : desired) {
			MidiPortInfo info = null;
			for (final MidiPortInfo candidate : ports) {
				if (candidate.name().equalsIgnoreCase(name)) {
					info = candidate;
					break;
				}
			}
			if (info == null) {
				if (strict) {
					closeDevices(devices);
					throw new PlayerException("MIDI device not found: " + name);
				}
				LOGGER.warn("MIDI device not found: {}", name);
				devices.add(null);
				continue;
			}
			try {
				devices.add(driver.openOutput(info));
			} catch (final MidiUnavailableException e) {
				if (strict) {
					closeDevices(devices);
					throw new PlayerException("MIDI device unavailable: " + name, e);
				}
				LOGGER.warn("MIDI device unavailable: {}", name, e);
				devices.add(null);
			}
		}
		openDevices.clear();
		openDevices.addAll(devices);
		openedNames = desired;
	}

	private void closeOpenDevices() {
		closeDevices(openDevices);
		openDevices.clear();
		openedNames = new String[0];
	}

	private void closeDevices(final List<MidiOutputDevice> devices) {
		for (final MidiOutputDevice device : devices) {
			if (device != null) {
				try {
					device.close();
				} catch (final IOException | RuntimeException e) {
					LOGGER.warn("Could not close MIDI device", e);
				}
			}
		}
	}

}
