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

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;

public class TestScorePlayerVisitor {

	private static final long Q = NoteDuration.Tick.QUARTER;

	private static Note quarter(final float position) {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, position);
		return note;
	}

	private static Rest quarterRest() {
		final Rest rest = new Rest();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		rest.setDuration(duration);
		rest.setPosition(0, 0);
		return rest;
	}

	private static List<String> play(final Note... notes) {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		for (final Note note : notes) {
			visitor.visitNote(note);
		}
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
				result.add(shortMessage.getCommand() + ":" + shortMessage.getData1() + "@"
						+ message.getTimestamp());
			}
		}
		return result;
	}

	@Test
	public void testStandardNotePlaysThreeQuarters() {
		final List<String> messages = play(quarter(0));
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q * 3 / 4), messages);
	}

	@Test
	public void testSlurPlaysFullValue() {
		final Note slurred = quarter(0);
		slurred.setSlur(true);
		final List<String> messages = play(slurred, quarter(0));
		// slurred note: full value; chain-ending note: 3/4 value
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q,
				ShortMessage.NOTE_ON + ":71@" + Q, ShortMessage.NOTE_OFF + ":71@" + (Q + Q * 3 / 4)), messages);
	}

	@Test
	public void testTieMergesIntoSingleNote() {
		final Note tied = quarter(0);
		tied.setTie(0, true);
		final List<String> messages = play(tied, quarter(0));
		// one note-on at 0, one note-off at the merged end (2 quarters)
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + 2 * Q), messages);
	}

	@Test
	public void testBrokenTieEndsAtSourceEnd() {
		final Note tied = quarter(0);
		tied.setTie(0, true);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(tied);
		visitor.visitRest(quarterRest());
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
				result.add(shortMessage.getCommand() + ":" + shortMessage.getData1() + "@" + message.getTimestamp());
			}
		}
		// the rest cannot continue the tie: off at the source note end
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q), result);
	}

}
