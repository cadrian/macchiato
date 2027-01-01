/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.midi.player;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestSplitStemChordPlayback {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void playsSecondaryVoiceWithoutDuration2() {
		final Staff staff = new Staff();
		final Chord chord = chord(NoteDuration.QUARTER, null);
		chord.setPosition(0, 0f);
		chord.setPosition2(0, 2f);
		staff.addElement(chord);
		final Note next = new Note();
		next.setDuration(duration(NoteDuration.QUARTER));
		next.setPosition(0, 4f);
		staff.addElement(next);

		final List<String> messages = play(staff);
		assertEquals(List.of(
				"ON:71@0",
				"ON:74@0",
				"OFF:71@" + Q * 3 / 4,
				"OFF:74@" + Q * 3 / 4,
				"ON:77@" + Q,
				"OFF:77@" + (Q + Q * 3 / 4)), messages);
	}

	@Test
	public void advancesByMinimumVoiceDuration() {
		final Staff staff = new Staff();
		final Chord chord = chord(NoteDuration.HALF, NoteDuration.QUARTER);
		chord.setPosition(0, 0f);
		chord.setPosition2(0, 2f);
		staff.addElement(chord);
		final Note next = new Note();
		next.setDuration(duration(NoteDuration.QUARTER));
		next.setPosition(0, 4f);
		staff.addElement(next);

		final List<String> messages = play(staff);
		assertEquals(List.of(
				"ON:71@0",
				"ON:74@0",
				"OFF:74@" + Q * 3 / 4,
				"ON:77@" + Q,
				"OFF:71@" + Q * 3 / 2,
				"OFF:77@" + (Q + Q * 3 / 4)), messages);
	}

	private static Chord chord(final NoteDuration primary, final NoteDuration secondary) {
		final Chord chord = new Chord();
		chord.setDuration(duration(primary));
		if (secondary != null) {
			chord.setDuration2(duration(secondary));
		}
		return chord;
	}

	private static Duration duration(final NoteDuration noteDuration) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return duration;
	}

	private static List<String> play(final Staff staff) {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitStaff(StaffPlaybackTimeline.of(staff));
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof final PlayerMidiMessage midi
						&& midi.getMessage() instanceof final ShortMessage sm) {
					if (sm.getCommand() == ShortMessage.NOTE_ON) {
						result.add("ON:" + sm.getData1() + "@" + timestamp);
					} else if (sm.getCommand() == ShortMessage.NOTE_OFF) {
						result.add("OFF:" + sm.getData1() + "@" + timestamp);
					}
				}
			}
		}
		return result;
	}

}
