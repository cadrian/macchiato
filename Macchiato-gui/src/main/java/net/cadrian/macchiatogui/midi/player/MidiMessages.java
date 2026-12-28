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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

final class MidiMessages {

	private final Map<Long, List<PlayerMessage>> messages = new TreeMap<>();

	MidiMessages() {
		// empty
	}

	// shortcut for MIDI short messages
	void addShortMessage(final MidiOutputDevice device, final long timestamp, final int command, final int channel,
			final int data1, final int data2) throws InvalidMidiDataException {
		final ShortMessage message = new ShortMessage();
		message.setMessage(command, channel, data1, data2);
		addMessage(new PlayerMidiMessage(device, message, timestamp), timestamp);
	}

	// UI-only message: triggers a highlight refresh even with no MIDI event
	void addUiMessage(final long timestamp) {
		addMessage(new PlayerUiMessage(timestamp), timestamp);
	}

	void addMessage(final PlayerMessage message, final long timestamp) {
		messages.computeIfAbsent(timestamp, k -> new ArrayList<>()).add(message);
	}

	void prependMessages(final long timestamp, final List<PlayerMessage> prefix) {
		if (prefix.isEmpty()) {
			return;
		}
		messages.computeIfAbsent(timestamp, k -> new ArrayList<>()).addAll(0, prefix);
	}

	public Iterable<Long> getTimestamps() {
		return messages.keySet();
	}

	public List<PlayerMessage> getDeviceMessages(final long timestamp) {
		return Collections.unmodifiableList(messages.get(timestamp));
	}

	public void accept(final PlayerSequencerMessageVisitor v) throws PlayerException {
		for (final List<PlayerMessage> messages : this.messages.values()) {
			for (final PlayerMessage message : messages) {
				message.accept(v);
			}
		}
	}

	@Override
	public String toString() {
		return "MidiMessages [messages=" + messages + "]";
	}

}