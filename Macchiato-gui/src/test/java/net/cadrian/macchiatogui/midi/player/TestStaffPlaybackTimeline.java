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
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestStaffPlaybackTimeline {

	private static final long Q = NoteDuration.Tick.QUARTER;

	@Test
	public void timingMatchesWrittenDurationForEveryElement() {
		final Clef clef = new Clef();
		final KeySignature key = new KeySignature();
		final Note grace = note(NoteDuration.EIGHTH, 0, null);
		grace.addArticulation(Articulation.GRACE);
		final Note note = note(NoteDuration.QUARTER, 0, null);
		final Chord chord = chord();
		final Rest rest = rest(NoteDuration.EIGHTH);
		final Bar bar = new Bar();
		final Note half = note(NoteDuration.HALF, 0, null);

		final Staff staff = new Staff();
		for (final VisibleElement element : new VisibleElement[] { clef, key, grace, note, chord, rest, bar, half }) {
			staff.addElement(element);
		}

		final StaffPlaybackTimeline timeline = StaffPlaybackTimeline.of(staff);
		assertEquals(staff.getElementsCount(), timeline.size());
		long tick = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			final long written = PlaybackTiming.writtenDuration(element);
			final StaffPlaybackTimeline.Entry entry = timeline.entry(i);
			assertEquals(i, entry.index());
			assertEquals(element, entry.modelElement());
			assertEquals(tick, entry.startTick());
			assertEquals(tick + written, entry.endTick());
			tick += written;
		}
		assertEquals(tick, timeline.totalTicks());
		assertEquals(NoteDuration.EIGHTH, chord.getDuration2().getDuration());
		assertEquals(0, timeline.entry(2).endTick() - timeline.entry(2).startTick()); // grace
		assertEquals(PlaybackTiming.writtenDuration(chord),
				timeline.entry(4).endTick() - timeline.entry(4).startTick());
	}

	@Test
	public void contextTracksClefKeyBarAccidentalsAndBarLength() {
		final Clef clef = new Clef();
		clef.setType(ClefType.BASS);
		final KeySignature key = new KeySignature();
		final TimeSignature timeSignature = new TimeSignature();
		timeSignature.setBeats(3);
		timeSignature.setBeatValue(NoteDuration.QUARTER);
		final Note sharp = note(NoteDuration.QUARTER, 0, Accidental.SHARP);
		final Note natural = note(NoteDuration.QUARTER, 0, Accidental.NATURAL);
		final Bar bar = new Bar();
		final Note afterBar = note(NoteDuration.QUARTER, 0, null);

		final Staff staff = new Staff();
		for (final VisibleElement element : new VisibleElement[] { clef, key, timeSignature, sharp, natural, bar,
				afterBar }) {
			staff.addElement(element);
		}

		final StaffPlaybackTimeline timeline = StaffPlaybackTimeline.of(staff);

		// Context is the state before visiting the element.
		assertEquals(ClefType.TREBLE, timeline.entry(0).context().clef().getType());
		assertEquals(4 * Q, timeline.entry(0).context().barLength());
		assertEquals(ClefType.BASS, timeline.entry(1).context().clef().getType());
		assertEquals(key.toString(), timeline.entry(2).context().keySignature().toString());
		assertEquals(3 * Q, timeline.entry(3).context().barLength());

		final KeySignature expectedBarKey = new KeySignature();
		clef.calculateMidiNoteAndUpdateKeySignature(sharp.getPosition(0), expectedBarKey,
				sharp.getAccidental(0));
		assertEquals(key.toString(), timeline.entry(3).context().barKeySignature().toString());
		assertEquals(expectedBarKey.toString(), timeline.entry(4).context().barKeySignature().toString());
		assertNotEquals(key.toString(), timeline.entry(4).context().barKeySignature().toString());

		// A bar resets the bar accidentals to the current key signature.
		assertEquals(key.toString(), timeline.entry(6).context().barKeySignature().toString());
		assertEquals(3 * Q, timeline.entry(6).context().barLength());
		assertEquals(3 * Q, timeline.totalTicks());
	}

	@Test
	public void pauseStylesShiftFollowingTimelineEntries() {
		final Note before = note(NoteDuration.QUARTER, 0, null);
		final TempoVariance fermata = new TempoVariance();
		fermata.setStyle(TempoVarianceStyle.FERMATA);
		fermata.setPause(2);
		final Note after = note(NoteDuration.QUARTER, 0, null);
		final Staff staff = new Staff();
		for (final VisibleElement element : new VisibleElement[] { before, fermata, after }) {
			staff.addElement(element);
		}
		final StaffPlaybackTimeline timeline = StaffPlaybackTimeline.of(staff);
		final long sixteenth = NoteDuration.Tick.SIXTEENTH;
		assertEquals(Q, timeline.entry(1).startTick());
		assertEquals(Q + 2 * sixteenth, timeline.entry(1).endTick());
		assertEquals(Q + 2 * sixteenth, timeline.entry(2).startTick());
		assertEquals(2 * Q + 2 * sixteenth, timeline.totalTicks());
	}

	@Test
	public void tiedAccidentalDoesNotLeakIntoNextBarState() {
		final Clef clef = new Clef();
		final KeySignature key = new KeySignature();
		final Note source = note(NoteDuration.QUARTER, 0, Accidental.SHARP);
		source.setTie(0, true);
		final Bar bar = new Bar();
		final Note continuation = note(NoteDuration.QUARTER, 0, null);
		final Note following = note(NoteDuration.QUARTER, 0, null);
		final Staff staff = new Staff();
		for (final VisibleElement element : new VisibleElement[] { clef, key, source, bar, continuation, following }) {
			staff.addElement(element);
		}
		final StaffPlaybackTimeline timeline = StaffPlaybackTimeline.of(staff);
		assertEquals(key.toString(), timeline.entry(5).context().barKeySignature().toString());
	}

	private static Note note(final NoteDuration noteDuration, final float position, final Accidental accidental) {
		final Note result = new Note();
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		result.setDuration(duration);
		result.setPosition(0, position);
		if (accidental != null) {
			result.setAccidental(0, accidental);
		}
		return result;
	}

	private static Rest rest(final NoteDuration noteDuration) {
		final Rest result = new Rest();
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		result.setDuration(duration);
		result.setPosition(0, 0);
		return result;
	}

	private static Chord chord() {
		final Chord result = new Chord();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		result.setDuration(duration);
		final Duration duration2 = new Duration();
		duration2.setDuration(NoteDuration.EIGHTH);
		result.setDuration2(duration2);
		result.addFirstNote(0f, null);
		return result;
	}

}
