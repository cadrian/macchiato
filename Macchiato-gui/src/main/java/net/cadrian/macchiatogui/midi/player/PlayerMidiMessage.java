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

import javax.sound.midi.MidiMessage;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

class PlayerMidiMessage implements PlayerMessage {

	private final MidiOutputDevice device;
	private final MidiMessage message;
	private final long timestamp;

	PlayerMidiMessage(final MidiOutputDevice device, final MidiMessage message, final long timestamp) {
		this.device = device;
		this.message = message;
		this.timestamp = timestamp;
	}

	public MidiOutputDevice getDevice() {
		return device;
	}

	public MidiMessage getMessage() {
		return message;
	}

	@Override
	public long getTimestamp() {
		return timestamp;
	}

	@Override
	public void accept(final PlayerMessageVisitor visitor) throws PlayerException {
		visitor.visitPlayerMidiMessage(this);
	}

	@Override
	public String toString() {
		return "PlayerMidiMessage [device=" + device + ", message=" + message + "]";
	}

}
