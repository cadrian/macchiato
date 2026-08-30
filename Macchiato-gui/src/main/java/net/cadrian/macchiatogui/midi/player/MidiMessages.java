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

import javax.sound.midi.MidiMessage;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

final class MidiMessages {

	private final Map<Long, List<DeviceMessage>> messages = new TreeMap<>();

	MidiMessages() {
		// empty
	}

	void add(final MidiOutputDevice device, final long timestamp, final MidiMessage message) {
		messages.computeIfAbsent(timestamp, k -> new ArrayList<>()).add(new DeviceMessage(device, timestamp, message));
	}

	public Iterable<Long> getTimestamps() {
		return messages.keySet();
	}

	public List<DeviceMessage> getDeviceMessages(final long timestamp) {
		return Collections.unmodifiableList(messages.get(timestamp));
	}

	@Override
	public String toString() {
		return "MidiMessages [messages=" + messages + "]";
	}

}