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

import java.io.IOException;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Transmitter;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

class JavaxMidiOutputDevice implements MidiOutputDevice {

	private final MidiDevice device;
	private final Receiver receiver;

	public JavaxMidiOutputDevice(final MidiDevice device) throws MidiUnavailableException {
		this.device = device;
		if (!device.isOpen()) {
			device.open();
		}
		receiver = device.getReceiver();
	}

	@Override
	public void send(final MidiMessage... messages) {
		for (final MidiMessage message : messages) {
			receiver.send(message, -1L);
		}
	}

	@Override
	public String getName() {
		return device.getDeviceInfo().getName();
	}

	@Override
	public void close() throws IOException {
		receiver.close();
		if (device.isOpen()) {
			device.close();
		}
	}

	@Override
	public Sequencer getSequencer() throws MidiUnavailableException {
		final Sequencer sequencer = MidiSystem.getSequencer(false);
		sequencer.open();
		final Transmitter transmitter = sequencer.getTransmitter();
		transmitter.setReceiver(receiver);
		return sequencer;
	}

	@Override
	public String toString() {
		return "JavaxMidiOutputDevice [device=" + device + ", receiver=" + receiver + "]";
	}

}
