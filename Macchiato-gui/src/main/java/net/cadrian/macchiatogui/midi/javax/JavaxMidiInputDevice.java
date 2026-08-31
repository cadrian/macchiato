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

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Transmitter;

import net.cadrian.macchiatogui.midi.MidiInputDevice;

class JavaxMidiInputDevice implements MidiInputDevice {

	private final MidiDevice device;
	private final Transmitter transmitter;

	public JavaxMidiInputDevice(final MidiDevice device) throws MidiUnavailableException {
		this.device = device;
		if (!device.isOpen()) {
			device.open();
		}
		transmitter = device.getTransmitter();
	}

	public void setReceiver(final Receiver receiver) {
		transmitter.setReceiver(receiver);
	}

	@Override
	public void close() {
		transmitter.close();
		if (device.isOpen()) {
			device.close();
		}
	}

	@Override
	public String toString() {
		return "JavaxMidiInputDevice [device=" + device + ", transmitter=" + transmitter + "]";
	}

}
