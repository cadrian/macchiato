/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestRestChordPlayback {

	@Test
	public void playsSecondaryChordAndAdvancesByMinimumDuration() {
		final Staff staff = new Staff();
		final RestChord restChord = new RestChord();
		final Chord chord = restChord.getChord();
		chord.setDuration(duration(NoteDuration.QUARTER));
		chord.setDuration2(duration(NoteDuration.HALF));
		chord.setPosition2(0, 0f);
		staff.addElement(restChord);
		final Note next = new Note();
		next.setDuration(duration(NoteDuration.QUARTER));
		next.setPosition(0, 2f);
		staff.addElement(next);

		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitStaff(StaffPlaybackTimeline.of(staff));
		visitor.finalizeTies();
		final List<Long> noteOnTimes = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerMidiMessage midiMessage
						&& midiMessage.getMessage() instanceof final ShortMessage sm
						&& sm.getCommand() == ShortMessage.NOTE_ON) {
					noteOnTimes.add(timestamp);
				}
			}
		}
		assertTrue(noteOnTimes.size() >= 2);
		assertEquals(Long.valueOf(0), noteOnTimes.get(0));
		assertEquals(Long.valueOf(NoteDuration.Tick.QUARTER), noteOnTimes.get(1));
	}

	private static Duration duration(final NoteDuration noteDuration) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return duration;
	}

}
