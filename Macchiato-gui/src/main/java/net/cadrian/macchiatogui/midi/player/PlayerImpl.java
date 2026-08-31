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
package net.cadrian.macchiatogui.midi.player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.ShortMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;
import net.cadrian.macchiatogui.midi.MidiDriver;
import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.midi.MidiPortInfo;
import net.cadrian.macchiatogui.midi.player.ScorePlayer.Listener;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

class PlayerImpl implements Player {

	private static final Logger LOGGER = LoggerFactory.getLogger(PlayerImpl.class);

	private final List<MidiOutputDevice> midiDevices;
	private final MidiMessages messages;
	private final Thread runner;

	private final AtomicReference<State> state = new AtomicReference<>(State.STOPPED);

	PlayerImpl(final ApplicationContext context, final Score score, final Listener listener) throws PlayerException {
		midiDevices = openMidiOutputDevices(context);
		if (midiDevices == null) {
			throw new PlayerException("No MIDI devices");
		}

		messages = new MidiMessages();
		final ScorePlayerVisitor player = new ScorePlayerVisitor(messages);
		final int staffCount = score.getStaffCount();
		for (int staffIndex = 0; staffIndex < staffCount; staffIndex++) {
			LOGGER.info("Adding events for staff {}", staffIndex);
			final Staff staff = score.getStaff(staffIndex);
			final StaffProperties staffProperties = staff.getProperties();
			final int deviceIndex = staffProperties.getDevice();
			if (deviceIndex < 0 || deviceIndex >= midiDevices.size()) {
				LOGGER.error("No device {} for staff {}", deviceIndex, staffIndex);
				throw new PlayerException("Missing device " + deviceIndex + " for staff " + staffIndex);
			}
			player.setChannel(staffProperties.getChannel());
			final MidiOutputDevice device = midiDevices.get(deviceIndex);
			player.setDevice(device);
			player.resetTimestamp();
			sendProgramChange(messages, staff, staffProperties, device);
			final int elementCount = staff.getElementsCount();
			for (int elementIndex = 0; elementIndex < elementCount; elementIndex++) {
				final VisibleElement element = staff.getElement(elementIndex);
				element.accept(player);
			}
		}

		// LOGGER.debug("Messages: {}", messages);

		runner = new Thread(new PlayerLoop(state, messages, listener));
		runner.setDaemon(true);
		runner.start();
	}

	private void setAndWaitState(final State set, final State wait) {
		synchronized (state) {
			state.set(set);
			state.notifyAll();
			do {
				try {
					state.wait(1000L);
				} catch (final InterruptedException e) {
					// ignored
				}
			} while (state.get() != wait);
		}
	}

	@Override
	public void play() throws PlayerException {
		switch (state.get()) {
		case PAUSED:
			setAndWaitState(State.RESUMING, State.PLAYING);
			break;
		case STOPPED:
			setAndWaitState(State.STARTING, State.PLAYING);
			break;
		default:
			throw new PlayerException("Wrong state: " + state);
		}
	}

	@Override
	public void pause() {
		switch (state.get()) {
		case PLAYING:
			setAndWaitState(State.PAUSING, State.PAUSED);
			break;
		default:
			// wrong state
		}
	}

	@Override
	public void stop() throws PlayerException {
		switch (state.get()) {
		case PLAYING:
		case PAUSED:
			setAndWaitState(State.STOPPING, State.STOPPED);
			try {
				close();
			} catch (final IOException e) {
				LOGGER.warn("Error closing MIDI devices", e);
			}
			break;
		default:
			throw new PlayerException("Wrong state: " + state);
		}
	}

	@Override
	public void close() throws IOException {
		for (final MidiOutputDevice device : midiDevices) {
			device.close();
		}
	}

	private void sendProgramChange(final MidiMessages messages, final Staff staff,
			final StaffProperties staffProperties, final MidiOutputDevice device) throws PlayerException {
		final int channel = staffProperties.getChannel();
		final StaffInstrument staffInstrument = staff.getInstrument();
		try {
			// 1. Control Change #0 : Bank Select MSB
			final ShortMessage msgMSB = new ShortMessage();
			msgMSB.setMessage(ShortMessage.CONTROL_CHANGE, channel, 0, staffInstrument.getBankMSB());
			messages.add(device, 0, msgMSB);

			// 2. Control Change #32 : Bank Select LSB
			final ShortMessage msgLSB = new ShortMessage();
			msgLSB.setMessage(ShortMessage.CONTROL_CHANGE, channel, 32, staffInstrument.getBankLSB());
			messages.add(device, 0, msgLSB);

			// 3. Program Change
			final ShortMessage msgPC = new ShortMessage();
			msgPC.setMessage(ShortMessage.PROGRAM_CHANGE, channel, staffInstrument.getPatch(), 0);
			messages.add(device, 0, msgPC);
		} catch (final InvalidMidiDataException e) {
			throw new PlayerException("Could not change patch", e);

		}
	}

	public List<MidiOutputDevice> openMidiOutputDevices(final ApplicationContext context) throws PlayerException {
		final String[] usedDevices = context.getOptions().getCollection(ApplicationOptions.USED_MIDI_DEVICES);
		if (usedDevices == null) {
			throw new PlayerException("No configured MIDI device");
		}
		final List<MidiOutputDevice> midiDevices = new ArrayList<>(usedDevices.length);
		final MidiDriver midiDriver = context.getMidiDriver();
		final List<MidiPortInfo> outputPorts = midiDriver.listOutputPorts();
		for (final String device : usedDevices) {
			for (final MidiPortInfo info : outputPorts) {
				if (info.name().equalsIgnoreCase(device)) {
					try {
						midiDevices.add(midiDriver.openOutput(info));
					} catch (final MidiUnavailableException e) {
						throw new PlayerException("Device unavailable", e);
					}
					break;
				}
			}
		}
		return midiDevices;
	}

}