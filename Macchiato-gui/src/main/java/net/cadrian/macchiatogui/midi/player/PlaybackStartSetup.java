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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;

/**
 * Restores MIDI state at a non-zero playback start tick: bank/program, control
 * changes, tempo, and notes already sounding at the start position.
 */
final class PlaybackStartSetup {

	private record DeviceChannel(MidiOutputDevice device, int channel) {
	}

	private record ControllerKey(DeviceChannel channel, int controller) {
	}

	private record NoteKey(MidiOutputDevice device, int channel, int note) {
	}

	private PlaybackStartSetup() {
		throw new IllegalStateException("no instance");
	}

	static void prepare(final MidiMessages messages, final long startTick) throws InvalidMidiDataException {
		if (startTick <= 0) {
			return;
		}
		final List<Long> timestamps = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			timestamps.add(timestamp);
		}

		final Map<DeviceChannel, Integer> bankMsb = new HashMap<>();
		final Map<DeviceChannel, Integer> bankLsb = new HashMap<>();
		final Map<DeviceChannel, Integer> programs = new HashMap<>();
		final Map<DeviceChannel, Map<Integer, Integer>> controllers = new LinkedHashMap<>();
		final Map<NoteKey, Integer> activeNotes = new LinkedHashMap<>();
		final Set<ControllerKey> existingControllerAtStart = new HashSet<>();
		final Set<DeviceChannel> existingProgramAtStart = new HashSet<>();
		final Set<NoteKey> existingNoteOnAtStart = new HashSet<>();
		final Set<NoteKey> existingNoteOffAtStart = new HashSet<>();
		PlayerTempoChangeMessage lastTempo = null;
		boolean existingTempoAtStart = false;

		for (final Long timestamp : timestamps) {
			if (timestamp > startTick) {
				break;
			}
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerTempoChangeMessage tempo) {
					if (timestamp <= startTick) {
						lastTempo = tempo;
					}
					if (timestamp == startTick) {
						existingTempoAtStart = true;
					}
					continue;
				}
				if (!(message instanceof final PlayerMidiMessage midi)) {
					continue;
				}
				final ShortMessage shortMessage = (ShortMessage) midi.getMessage();
				final DeviceChannel dc = new DeviceChannel(midi.getDevice(), shortMessage.getChannel());
				final int command = shortMessage.getCommand();
				if (timestamp < startTick) {
					switch (command) {
					case ShortMessage.CONTROL_CHANGE:
						final int controller = shortMessage.getData1();
						final int value = shortMessage.getData2();
						if (controller == 0) {
							bankMsb.put(dc, value);
						} else if (controller == 32) {
							bankLsb.put(dc, value);
						} else {
							controllers.computeIfAbsent(dc, k -> new LinkedHashMap<>()).put(controller, value);
						}
						break;
					case ShortMessage.PROGRAM_CHANGE:
						programs.put(dc, shortMessage.getData1());
						break;
					case ShortMessage.NOTE_ON:
						final NoteKey onKey = new NoteKey(dc.device(), dc.channel(), shortMessage.getData1());
						if (shortMessage.getData2() > 0) {
							activeNotes.put(onKey, shortMessage.getData2());
						} else {
							activeNotes.remove(onKey);
						}
						break;
					case ShortMessage.NOTE_OFF:
						activeNotes.remove(new NoteKey(dc.device(), dc.channel(), shortMessage.getData1()));
						break;
					default:
						break;
					}
				} else {
					switch (command) {
					case ShortMessage.CONTROL_CHANGE:
						existingControllerAtStart.add(new ControllerKey(dc, shortMessage.getData1()));
						break;
					case ShortMessage.PROGRAM_CHANGE:
						existingProgramAtStart.add(dc);
						break;
					case ShortMessage.NOTE_ON:
						final NoteKey noteKey = new NoteKey(dc.device(), dc.channel(), shortMessage.getData1());
						if (shortMessage.getData2() > 0) {
							existingNoteOnAtStart.add(noteKey);
						} else {
							existingNoteOffAtStart.add(noteKey);
						}
						break;
					case ShortMessage.NOTE_OFF:
						existingNoteOffAtStart.add(new NoteKey(dc.device(), dc.channel(), shortMessage.getData1()));
						break;
					default:
						break;
					}
				}
			}
		}

		final List<PlayerMessage> prefix = new ArrayList<>();
		if (lastTempo != null && !existingTempoAtStart) {
			prefix.add(new PlayerTempoChangeMessage(lastTempo.getTempo(), lastTempo.getBeat(), startTick));
		}

		final Set<DeviceChannel> stateChannels = new HashSet<>();
		stateChannels.addAll(bankMsb.keySet());
		stateChannels.addAll(bankLsb.keySet());
		stateChannels.addAll(programs.keySet());
		for (final DeviceChannel dc : stateChannels) {
			if (bankMsb.containsKey(dc)
					&& !existingControllerAtStart.contains(new ControllerKey(dc, 0))) {
				prefix.add(shortMessage(dc, startTick, ShortMessage.CONTROL_CHANGE, 0, bankMsb.get(dc)));
			}
			if (bankLsb.containsKey(dc)
					&& !existingControllerAtStart.contains(new ControllerKey(dc, 32))) {
				prefix.add(shortMessage(dc, startTick, ShortMessage.CONTROL_CHANGE, 32, bankLsb.get(dc)));
			}
			if (programs.containsKey(dc) && !existingProgramAtStart.contains(dc)) {
				prefix.add(shortMessage(dc, startTick, ShortMessage.PROGRAM_CHANGE, programs.get(dc), 0));
			}
		}
		for (final Map.Entry<DeviceChannel, Map<Integer, Integer>> entry : controllers.entrySet()) {
			for (final Map.Entry<Integer, Integer> cc : entry.getValue().entrySet()) {
				final DeviceChannel dc = entry.getKey();
				final int controller = cc.getKey();
				if (!existingControllerAtStart.contains(new ControllerKey(dc, controller))) {
					prefix.add(shortMessage(dc, startTick, ShortMessage.CONTROL_CHANGE, controller, cc.getValue()));
				}
			}
		}
		for (final Map.Entry<NoteKey, Integer> entry : activeNotes.entrySet()) {
			final NoteKey key = entry.getKey();
			if (!existingNoteOnAtStart.contains(key) && !existingNoteOffAtStart.contains(key)) {
				final ShortMessage noteOn = new ShortMessage();
				noteOn.setMessage(ShortMessage.NOTE_ON, key.channel(), key.note(), entry.getValue());
				prefix.add(new PlayerMidiMessage(key.device(), noteOn, startTick));
			}
		}
		messages.prependMessages(startTick, prefix);
		messages.addUiMessage(startTick);
	}

	private static PlayerMidiMessage shortMessage(final DeviceChannel dc, final long timestamp, final int command,
			final int data1, final int data2) throws InvalidMidiDataException {
		final ShortMessage message = new ShortMessage();
		message.setMessage(command, dc.channel(), data1, data2);
		return new PlayerMidiMessage(dc.device(), message, timestamp);
	}

}
