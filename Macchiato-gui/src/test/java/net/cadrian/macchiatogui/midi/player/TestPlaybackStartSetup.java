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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.midi.MidiOutputDevice;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class TestPlaybackStartSetup {

	private static final class DummyDevice implements MidiOutputDevice {
		@Override
		public String getName() {
			return "dummy";
		}

		@Override
		public void send(final MidiMessage... messages) {
			// not used
		}

		@Override
		public void close() throws IOException {
			// not used
		}

		@Override
		public Sequencer getSequencer() {
			throw new UnsupportedOperationException();
		}
	}

	private static List<String> describeAt(final MidiMessages messages, final long timestamp) {
		final List<String> result = new ArrayList<>();
		for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
			if (message instanceof final PlayerTempoChangeMessage tempo) {
				result.add("TEMPO:" + tempo.getTempo());
			} else if (message instanceof final PlayerMidiMessage midi) {
				final ShortMessage sm = (ShortMessage) midi.getMessage();
				result.add(sm.getCommand() + ":" + sm.getData1() + "/" + sm.getData2());
			} else if (message instanceof PlayerUiMessage) {
				result.add("UI");
			}
		}
		return result;
	}

	@Test
	public void restoresStateAndActiveNotesBeforeExistingEvents() throws Exception {
		final MidiOutputDevice device = new DummyDevice();
		final MidiMessages messages = new MidiMessages();
		final Duration quarter = new Duration();
		quarter.setDuration(NoteDuration.QUARTER);
		messages.addMessage(new PlayerTempoChangeMessage(90, quarter, 0), 0);
		messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, 0, 0, 1);
		messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, 0, 32, 2);
		messages.addShortMessage(device, 0, ShortMessage.PROGRAM_CHANGE, 0, 5, 0);
		messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, 0, 7, 40);
		messages.addShortMessage(device, 0, ShortMessage.NOTE_ON, 0, 60, 90);
		messages.addShortMessage(device, 1000, ShortMessage.NOTE_OFF, 0, 60, 0);
		messages.addShortMessage(device, 500, ShortMessage.NOTE_ON, 0, 62, 70);

		PlaybackStartSetup.prepare(messages, 500);

		final List<String> atStart = describeAt(messages, 500);
		assertEquals(List.of("TEMPO:90", ShortMessage.CONTROL_CHANGE + ":0/1",
				ShortMessage.CONTROL_CHANGE + ":32/2", ShortMessage.PROGRAM_CHANGE + ":5/0",
				ShortMessage.CONTROL_CHANGE + ":7/40", ShortMessage.NOTE_ON + ":60/90",
				ShortMessage.NOTE_ON + ":62/70", "UI"), atStart);
		assertEquals(List.of(ShortMessage.NOTE_OFF + ":60/0"), describeAt(messages, 1000));
	}

	@Test
	public void doesNotOverrideControllerOrTempoAlreadyAtStart() throws Exception {
		final MidiOutputDevice device = new DummyDevice();
		final MidiMessages messages = new MidiMessages();
		final Duration quarter = new Duration();
		quarter.setDuration(NoteDuration.QUARTER);
		messages.addMessage(new PlayerTempoChangeMessage(90, quarter, 0), 0);
		messages.addShortMessage(device, 0, ShortMessage.CONTROL_CHANGE, 0, 7, 40);
		messages.addMessage(new PlayerTempoChangeMessage(120, quarter, 500), 500);
		messages.addShortMessage(device, 500, ShortMessage.CONTROL_CHANGE, 0, 7, 90);

		PlaybackStartSetup.prepare(messages, 500);

		final List<String> atStart = describeAt(messages, 500);
		assertEquals(List.of("TEMPO:120", ShortMessage.CONTROL_CHANGE + ":7/90", "UI"), atStart);
	}

	@Test
	public void visitorFiltersEventsBeforeStartTick() throws Exception {
		final MidiOutputDevice device = new DummyDevice();
		final MidiMessages messages = new MidiMessages();
		final Duration quarter = new Duration();
		quarter.setDuration(NoteDuration.QUARTER);
		messages.addMessage(new PlayerTempoChangeMessage(90, quarter, 100), 100);
		messages.addShortMessage(device, 100, ShortMessage.CONTROL_CHANGE, 0, 7, 40);
		messages.addUiMessage(100);
		messages.addMessage(new PlayerTempoChangeMessage(120, quarter, 500), 500);
		messages.addShortMessage(device, 500, ShortMessage.CONTROL_CHANGE, 0, 7, 90);
		messages.addUiMessage(500);

		final Sequence masterSequence = new Sequence(Sequence.PPQ, (int) NoteDuration.Tick.QUARTER);
		masterSequence.createTrack();
		final Map<MidiOutputDevice, Sequence> sequences = new HashMap<>();
		sequences.put(device, masterSequence);
		final PlayerSequencerMessageVisitor visitor = new PlayerSequencerMessageVisitor(masterSequence, sequences, 500);
		messages.accept(visitor);

		int filteredEvents = 0;
		for (int i = 0; i < masterSequence.getTracks()[0].size(); i++) {
			final MidiEvent event = masterSequence.getTracks()[0].get(i);
			if (event.getMessage() instanceof final MetaMessage meta
					&& meta.getType() == PlayerSequencerImpl.META_END_OF_TRACK) {
				continue;
			}
			filteredEvents++;
			assertEquals(500, event.getTick());
			assertTrue(!(event.getMessage() instanceof MetaMessage)
					|| ((MetaMessage) event.getMessage()).getType() == PlayerSequencerImpl.META_UI_TRIGGER
							|| ((MetaMessage) event.getMessage()).getType() == 0x51);
		}
		assertEquals(3, filteredEvents);
	}

}
