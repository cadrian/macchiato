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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.ShortMessage;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestScorePlayerVisitor {

	private static final long Q = NoteDuration.Tick.QUARTER;

	private static Note quarter(final float position) {
		return note(NoteDuration.QUARTER, position);
	}

	private static Note note(final NoteDuration noteDuration, final float position) {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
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

	private static void collect(final MidiMessages messages, final List<String> result) {
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof PlayerUiMessage) {
					result.add("UI@" + message.getTimestamp());
				} else {
					final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
					result.add(
							shortMessage.getCommand() + ":" + shortMessage.getData1() + "@" + message.getTimestamp());
				}
			}
		}
	}

	private static List<String> play(final Note... notes) {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		for (final Note note : notes) {
			visitor.visitNote(note);
		}
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		collect(messages, result);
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
	public void testTiedAccidentalCarriesAcrossBarWithoutBeingWritten() {
		final Note source = quarter(0);
		source.setAccidental(0, Accidental.SHARP);
		source.setTie(0, true);
		final Bar bar = new Bar();
		final Note continuation = quarter(0);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(source);
		visitor.visitBar(bar);
		visitor.visitNote(continuation);
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":72@0", ShortMessage.NOTE_OFF + ":72@" + 2 * Q), result);
	}

	@Test
	public void testMismatchedTieDoesNotExtendChain() {
		final Note source = quarter(0);
		source.setAccidental(0, Accidental.SHARP);
		source.setTie(0, true);
		final Note target = quarter(2);
		final List<String> messages = play(source, target);
		assertTrue(messages.contains(ShortMessage.NOTE_OFF + ":72@" + Q));
		assertTrue(messages.contains(ShortMessage.NOTE_ON + ":74@" + Q));
	}

	@Test
	public void testExplicitAccidentalOverridesTiedCarry() {
		final Note source = quarter(0);
		source.setAccidental(0, Accidental.SHARP);
		source.setTie(0, true);
		final Bar bar = new Bar();
		final Note continuation = quarter(0);
		continuation.setAccidental(0, Accidental.NATURAL);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(source);
		visitor.visitBar(bar);
		visitor.visitNote(continuation);
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertTrue(result.contains(ShortMessage.NOTE_OFF + ":72@" + Q));
		assertTrue(result.contains(ShortMessage.NOTE_ON + ":71@" + Q));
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
		collect(messages, result);
		// the rest cannot continue the tie: off at the source note end;
		// the rest emits UI triggers at both ends
		assertEquals(
				List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q, "UI@" + Q, "UI@" + 2 * Q),
				result);
	}

	@Test
	public void testTempoVariancePauseDelaysFollowingNotes() {
		final TempoVariance fermata = new TempoVariance();
		fermata.setStyle(TempoVarianceStyle.FERMATA);
		fermata.setPause(2);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitTempoVariance(fermata);
		visitor.visitNote(quarter(0));
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		final long pause = 2 * NoteDuration.Tick.SIXTEENTH;
		assertEquals(List.of("UI@0", "UI@" + pause, ShortMessage.NOTE_ON + ":71@" + pause,
				ShortMessage.NOTE_OFF + ":71@" + (pause + Q * 3 / 4)), result);
	}

	@Test
	public void testRestEmitsUiTriggers() {
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitRest(quarterRest());
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of("UI@0", "UI@" + Q), result);
	}

	@Test
	public void testMultiRestBarEmitsUiTriggerPerBar() {
		final TimeSignature timeSignature = new TimeSignature();
		timeSignature.setBeats(4);
		timeSignature.setBeatValue(NoteDuration.QUARTER);
		final MultiRestBar multiRest = new MultiRestBar();
		multiRest.setBarCount(3);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitTimeSignature(timeSignature);
		visitor.visitMultiRestBar(multiRest);
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of("UI@0", "UI@" + 4 * Q, "UI@" + 8 * Q, "UI@" + 12 * Q), result);
	}

	@Test
	public void testDottedAndDoubleDottedDurations() {
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(new MidiMessages());
		final Duration dotted = new Duration();
		dotted.setDuration(NoteDuration.QUARTER);
		dotted.setDotted(1);
		assertEquals(Q * 3 / 2, visitor.computeDuration(dotted));
		final Duration doubleDotted = new Duration();
		doubleDotted.setDuration(NoteDuration.QUARTER);
		doubleDotted.setDotted(2);
		assertEquals(Q * 7 / 4, visitor.computeDuration(doubleDotted));
	}

	@Test
	public void testStaccatoPlaysHalfValue() {
		final Note staccato = quarter(0);
		staccato.addArticulation(Articulation.STACCATO);
		final List<String> messages = play(staccato);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q / 2), messages);
	}

	@Test
	public void testStaccatissimoPlaysQuarterValue() {
		final Note staccatissimo = quarter(0);
		staccatissimo.addArticulation(Articulation.STACCATISSIMO);
		final List<String> messages = play(staccatissimo);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q / 4), messages);
	}

	@Test
	public void testTenutoPlaysFullValue() {
		final Note tenuto = quarter(0);
		tenuto.addArticulation(Articulation.TENUTO);
		final List<String> messages = play(tenuto);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q), messages);
	}

	@Test
	public void testSlurWinsOverStaccato() {
		final Note slurredStaccato = quarter(0);
		slurredStaccato.setSlur(true);
		slurredStaccato.addArticulation(Articulation.STACCATO);
		final List<String> messages = play(slurredStaccato, quarter(0));
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q,
				ShortMessage.NOTE_ON + ":71@" + Q, ShortMessage.NOTE_OFF + ":71@" + (Q + Q * 3 / 4)), messages);
	}

	@Test
	public void testAccentBoostsVelocity() {
		final Note accented = quarter(0);
		accented.addArticulation(Articulation.ACCENT);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(accented);
		visitor.finalizeTies();
		// default velocity 64, accent: 64 * 5/4 = 80
		assertEquals(List.of("ON:71@0 vel 80", "OFF:71@" + Q * 3 / 4 + " vel 0"), collectWithVelocity(messages));
	}

	@Test
	public void testAccentVelocityCapped() {
		final Dynamic loud = new Dynamic();
		loud.setVelocity(120);
		final Note accented = quarter(0);
		accented.addArticulation(Articulation.ACCENT);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitDynamic(loud);
		visitor.visitNote(accented);
		visitor.finalizeTies();
		// 120 * 5/4 = 150, capped at 127
		assertEquals(List.of("ON:71@0 vel 127", "OFF:71@" + Q * 3 / 4 + " vel 0"), collectWithVelocity(messages));
	}

	@Test
	public void testMarcatoBoostsVelocity() {
		final Note marcato = quarter(0);
		marcato.addArticulation(Articulation.MARCATO);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(marcato);
		visitor.finalizeTies();
		// default velocity 64, marcato: 64 * 3/2 = 96
		assertEquals(List.of("ON:71@0 vel 96", "OFF:71@" + Q * 3 / 4 + " vel 0"), collectWithVelocity(messages));
	}

	@Test
	public void testGraceStealsTimeFromFollowingNote() {
		final Note grace = note(NoteDuration.EIGHTH, 0);
		grace.addArticulation(Articulation.GRACE);
		grace.setSlur(true);
		final Note main = note(NoteDuration.HALF, 0);
		final Note next = quarter(0);
		final List<String> messages = play(grace, main, next);
		// grace: written 8th (Q/2) played at 1/4 of it, slurred so full value;
		// it takes no written time, so the main half is delayed by the grace
		// length but its written end (and everything after) is unshifted
		final long g = Q / 2 / 4;
		assertEquals(
				List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + g,
						ShortMessage.NOTE_ON + ":71@" + g, ShortMessage.NOTE_OFF + ":71@" + (g + 2 * Q * 3 / 4),
						ShortMessage.NOTE_ON + ":71@" + 2 * Q, ShortMessage.NOTE_OFF + ":71@" + (2 * Q + Q * 3 / 4)),
				messages);
	}

	@Test
	public void testGraceChainSplitsStolenWindow() {
		final Note grace1 = note(NoteDuration.EIGHTH, 1);
		grace1.addArticulation(Articulation.GRACE);
		grace1.setSlur(true);
		final Note grace2 = note(NoteDuration.EIGHTH, 0);
		grace2.addArticulation(Articulation.GRACE);
		grace2.setSlur(true);
		final Note main = quarter(0);
		final List<String> messages = play(grace1, grace2, main);
		final long g = Q / 2 / 4;
		assertEquals(
				List.of(ShortMessage.NOTE_ON + ":72@0", ShortMessage.NOTE_OFF + ":72@" + g,
						ShortMessage.NOTE_ON + ":71@" + g, ShortMessage.NOTE_OFF + ":71@" + 2 * g,
						ShortMessage.NOTE_ON + ":71@" + 2 * g, ShortMessage.NOTE_OFF + ":71@" + (2 * g + Q * 3 / 4)),
				messages);
	}

	@Test
	public void testGraceTakesNoWrittenTime() {
		final Note grace = note(NoteDuration.EIGHTH, 1);
		grace.addArticulation(Articulation.GRACE);
		grace.setSlur(true);
		final Note main = quarter(0);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(grace);
		visitor.visitNote(main);
		// the main note's written end is exactly one quarter after the grace's
		// written position: the grace stole time from the head, not from the
		// timeline (staff durations stay in sync across staves)
		final long g = Q / 2 / 4;
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(ShortMessage.NOTE_OFF + ":71@" + (g + Q * 3 / 4), result.get(result.size() - 1));
	}

	@Test
	public void testTimelineVisitMatchesDirectStaffWalk() {
		final Clef clef = new Clef();
		clef.setType(ClefType.BASS);
		final KeySignature key = new KeySignature();
		final TimeSignature timeSignature = new TimeSignature();
		timeSignature.setBeats(3);
		timeSignature.setBeatValue(NoteDuration.QUARTER);
		final Note note = quarter(0);
		final Note muted = quarter(1);
		muted.setMuted(true);
		final Note grace = note(NoteDuration.EIGHTH, 1);
		grace.addArticulation(Articulation.GRACE);
		grace.setSlur(true);
		final Note main = note(NoteDuration.HALF, 0);
		final Rest rest = quarterRest();
		final Bar bar = new Bar();
		final MultiRestBar multiRest = new MultiRestBar();
		multiRest.setBarCount(2);
		final Note after = quarter(0);

		final Staff staff = new Staff();
		for (final VisibleElement element : new VisibleElement[] { clef, key, timeSignature, note, muted, grace, main,
				rest, bar, multiRest, after }) {
			staff.addElement(element);
		}

		final List<String> direct = new ArrayList<>();
		final MidiMessages directMessages = new MidiMessages();
		final ScorePlayerVisitor directVisitor = new ScorePlayerVisitor(directMessages);
		directVisitor.resetTimestamp();
		for (int i = 0; i < staff.getElementsCount(); i++) {
			staff.getElement(i).accept(directVisitor);
		}
		directVisitor.finishStaff();
		directVisitor.finalizeTies();
		collect(directMessages, direct);

		final List<String> timeline = new ArrayList<>();
		final MidiMessages timelineMessages = new MidiMessages();
		final ScorePlayerVisitor timelineVisitor = new ScorePlayerVisitor(timelineMessages);
		timelineVisitor.visitStaff(StaffPlaybackTimeline.of(staff));
		timelineVisitor.finishStaff();
		timelineVisitor.finalizeTies();
		collect(timelineMessages, timeline);

		assertEquals(direct, timeline);
	}


	@Test
	public void mutedNoteAdvancesTimelineWithoutMidiNoteEvents() {
		final Note muted = quarter(2);
		muted.setMuted(true);
		final Note after = quarter(4);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(muted);
		visitor.visitNote(after);
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of("UI@0", "UI@" + Q, ShortMessage.NOTE_ON + ":77@" + Q,
				ShortMessage.NOTE_OFF + ":77@" + (Q + Q * 3 / 4)), result);
	}

	@Test
	public void mutedChordWithDuration2AdvancesByMinimumDuration() {
		final Chord chord = new Chord();
		final Duration shortDuration = new Duration();
		shortDuration.setDuration(NoteDuration.QUARTER);
		chord.setDuration(shortDuration);
		final Duration longDuration = new Duration();
		longDuration.setDuration(NoteDuration.HALF);
		chord.setDuration2(longDuration);
		chord.setPosition(0, 0);
		chord.setMuted(true);
		final Note after = quarter(2);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitChord(chord);
		visitor.visitNote(after);
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of("UI@0", "UI@" + Q, ShortMessage.NOTE_ON + ":74@" + Q,
				ShortMessage.NOTE_OFF + ":74@" + (Q + Q * 3 / 4)), result);
	}

	@Test
	public void mutedGraceIsSilentAndAddsNoDelay() {
		final Note mutedGrace = note(NoteDuration.EIGHTH, 0);
		mutedGrace.addArticulation(Articulation.GRACE);
		mutedGrace.setMuted(true);
		final Note after = quarter(0);
		final List<String> result = play(mutedGrace, after);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q * 3 / 4), result);
	}

	@Test
	public void mutedMainAfterGraceClearsDelayAndKeepsFollowingTime() {
		final Note grace = note(NoteDuration.EIGHTH, 0);
		grace.addArticulation(Articulation.GRACE);
		final Note mutedMain = quarter(2);
		mutedMain.setMuted(true);
		final Note after = quarter(4);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(grace);
		visitor.visitNote(mutedMain);
		visitor.visitNote(after);
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		// grace sounds briefly, muted main emits only UI triggers, and the next note
		// begins exactly at the muted main's written end (Q).
		assertTrue(result.contains("UI@" + Q));
		assertTrue(result.contains(ShortMessage.NOTE_ON + ":77@" + Q));
		assertFalse(result.stream().anyMatch(event -> event.contains(":74@")));
	}

	@Test
	public void mutedMemberBreaksTieChainWithoutExtendingSound() {
		final Note tied = quarter(0);
		tied.setTie(0, true);
		final Note mutedTied = quarter(0);
		mutedTied.setTie(0, true);
		mutedTied.setMuted(true);
		final Note after = quarter(4);
		final MidiMessages messages = new MidiMessages();
		final ScorePlayerVisitor visitor = new ScorePlayerVisitor(messages);
		visitor.visitNote(tied);
		visitor.visitNote(mutedTied);
		visitor.visitNote(after);
		visitor.finalizeTies();
		final List<String> result = new ArrayList<>();
		collect(messages, result);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", "UI@" + Q, ShortMessage.NOTE_OFF + ":71@" + Q,
				"UI@" + 2 * Q, ShortMessage.NOTE_ON + ":77@" + (2 * Q),
				ShortMessage.NOTE_OFF + ":77@" + (2 * Q + Q * 3 / 4)), result);
	}

	@Test
	public void hiddenNoteStillPlaysNormally() {
		final Note hidden = quarter(0);
		hidden.setVisibility(Visibility.NEVER);
		final List<String> result = play(hidden);
		assertEquals(List.of(ShortMessage.NOTE_ON + ":71@0", ShortMessage.NOTE_OFF + ":71@" + Q * 3 / 4), result);
	}

	private static List<String> collectWithVelocity(final MidiMessages messages) {
		final List<String> result = new ArrayList<>();
		for (final Long timestamp : messages.getTimestamps()) {
			for (final PlayerMessage message : messages.getDeviceMessages(timestamp)) {
				if (message instanceof PlayerUiMessage) {
					result.add("UI@" + message.getTimestamp());
				} else {
					final ShortMessage shortMessage = (ShortMessage) ((PlayerMidiMessage) message).getMessage();
					final String command = shortMessage.getCommand() == ShortMessage.NOTE_ON ? "ON" : "OFF";
					result.add(command + ":" + shortMessage.getData1() + "@" + message.getTimestamp() + " vel "
							+ shortMessage.getData2());
				}
			}
		}
		return result;
	}

}
