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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Map;

import javax.sound.midi.Sequence;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Tempo;

public class TestPlaybackCountdown {

	private static Duration duration(final NoteDuration noteDuration, final int dotted, final int tupletDivisor) {
		final Duration result = new Duration();
		result.setDuration(noteDuration);
		result.setDotted(dotted);
		result.setTupletDivisor(tupletDivisor);
		return result;
	}

	private static Tempo tempo(final int bpm, final Duration base) {
		final Tempo result = new Tempo();
		result.setTempo(bpm);
		result.setBase(base);
		return result;
	}

	private static Note quarterNote() {
		final Note note = new Note();
		note.setDuration(duration(NoteDuration.QUARTER, 0, 1));
		note.setPosition(0, 0);
		return note;
	}

	@Test
	public void defaultTempoUsedWhenScoreHasNoTempo() {
		final Score score = new Score("empty");
		score.addStaff(new Staff());
		final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(score, 4);
		assertEquals(4, plan.tickCount());
		assertEquals(1_000_000_000.0, plan.nanosPerTick(), 0.001);
		assertEquals(4_000_000_000L, plan.totalNanos());
	}

	@Test
	public void zeroOrNegativeCountDisablesCountdown() {
		final Score score = new Score("empty");
		score.addStaff(new Staff());
		assertSame(PlaybackCountdown.CountdownPlan.NONE, PlaybackCountdown.plan(score, 0));
		assertSame(PlaybackCountdown.CountdownPlan.NONE, PlaybackCountdown.plan(score, -3));
		assertTrue(PlaybackCountdown.CountdownPlan.NONE.isEmpty());
	}

	@Test
	public void largeCountIsNotLimitedToSixty() {
		final Score score = new Score("empty");
		score.addStaff(new Staff());
		final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(score, 999);
		assertEquals(999, plan.tickCount());
		assertEquals(1_000_000_000.0, plan.nanosPerTick(), 0.001);
		assertEquals(999_000_000_000L, plan.totalNanos());
	}

	@Test
	public void firstTempoIsChosenByEarliestWrittenTick() {
		final Score score = new Score("first");
		final Staff later = new Staff();
		later.addElement(quarterNote());
		later.addElement(tempo(120, duration(NoteDuration.QUARTER, 0, 1)));
		score.addStaff(later);
		final Staff earlier = new Staff();
		earlier.addElement(tempo(240, duration(NoteDuration.QUARTER, 0, 1)));
		score.addStaff(earlier);

		final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(score, 2);
		assertEquals(250_000_000.0, plan.nanosPerTick(), 0.001);
		assertEquals(500_000_000L, plan.totalNanos());
	}

	@Test
	public void firstTempoTieKeepsEarlierStaffOrder() {
		final Score score = new Score("tie");
		final Staff first = new Staff();
		first.addElement(tempo(60, duration(NoteDuration.QUARTER, 0, 1)));
		score.addStaff(first);
		final Staff second = new Staff();
		second.addElement(tempo(240, duration(NoteDuration.QUARTER, 0, 1)));
		score.addStaff(second);

		final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(score, 1);
		assertEquals(1_000_000_000.0, plan.nanosPerTick(), 0.001);
	}

	@Test
	public void tempoTimingConvertsBaseDottedAndTupletDurations() {
		assertTempoTiming(60, NoteDuration.QUARTER, 0, 1, 60.0, 1_000_000L);
		assertTempoTiming(60, NoteDuration.HALF, 0, 1, 120.0, 500_000L);
		assertTempoTiming(60, NoteDuration.QUARTER, 1, 1, 90.0, 666_667L);
		assertTempoTiming(60, NoteDuration.QUARTER, 2, 1, 105.0, 571_429L);
		assertTempoTiming(60, NoteDuration.QUARTER, 0, 3, 40.0, 1_500_000L);
	}

	@Test
	public void countdownUsesTempoBeatDurationRegardlessOfBaseNotation() throws Exception {
		final Score score = new Score("base");
		final Staff staff = new Staff();
		staff.addElement(tempo(120, duration(NoteDuration.HALF, 1, 1)));
		score.addStaff(staff);
		final PlaybackCountdown.CountdownPlan plan = PlaybackCountdown.plan(score, 3);
		assertEquals(500_000_000.0, plan.nanosPerTick(), 0.001);
		assertEquals(1_500_000_000L, plan.totalNanos());

		final PlayerSequencerMessageVisitor visitor = new PlayerSequencerMessageVisitor(
				new Sequence(Sequence.PPQ, (int) NoteDuration.Tick.QUARTER), Map.of());
		final Duration dottedHalf = duration(NoteDuration.HALF, 1, 1);
		assertEquals(166_667L, visitor.computeMPQN(120, dottedHalf));
	}

	private static void assertTempoTiming(final int bpm, final NoteDuration noteDuration, final int dotted,
			final int tupletDivisor, final double expectedQuarterBpm, final long expectedMicrosPerQuarter) {
		final Duration base = duration(noteDuration, dotted, tupletDivisor);
		final TempoTiming timing = TempoTiming.of(bpm, base);
		assertEquals(expectedQuarterBpm, timing.quarterBpm(), 0.001);
		assertEquals(expectedMicrosPerQuarter, timing.microsPerQuarter());
		assertEquals(60_000_000_000.0 / bpm, timing.nanosPerBeat(), 0.001);
	}

}
