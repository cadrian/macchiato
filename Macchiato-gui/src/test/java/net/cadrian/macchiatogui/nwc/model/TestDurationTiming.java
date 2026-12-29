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
package net.cadrian.macchiatogui.nwc.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TestDurationTiming {

	private static Duration duration(final NoteDuration noteDuration, final int dotted, final int divisor,
			final int time) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		duration.setDotted(dotted);
		duration.setTupletDivisor(divisor);
		if (time > 0) {
			duration.setTupletTime(time);
		}
		return duration;
	}

	@Test
	public void nonTupletDurationsAreUnchanged() {
		assertEquals(NoteDuration.Tick.QUARTER, DurationTiming.ticks(duration(NoteDuration.QUARTER, 0, 1, 0)));
		assertEquals(NoteDuration.Tick.QUARTER * 3 / 2,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 1, 1, 0)));
		assertEquals(NoteDuration.Tick.QUARTER * 7 / 4,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 2, 1, 0)));
	}

	@Test
	public void tripletThreeOnTwoUsesTwoThirdsFactor() {
		assertEquals(NoteDuration.Tick.QUARTER * 2 / 3,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 0, 3, 2)));
		assertEquals(NoteDuration.Tick.EIGHTH * 2 / 3,
				DurationTiming.ticks(duration(NoteDuration.EIGHTH, 0, 3, 2)));
		// Legacy divisor-only triplet metadata still resolves to 3-on-2.
		assertEquals(NoteDuration.Tick.QUARTER * 2 / 3,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 0, 3, 0)));
	}

	@Test
	public void dupletTwoOnThreeUsesThreeHalvesFactor() {
		assertEquals(NoteDuration.Tick.QUARTER * 3 / 2,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 0, 2, 3)));
		assertEquals(NoteDuration.Tick.QUARTER * 3,
				DurationTiming.ticks(duration(NoteDuration.HALF, 0, 2, 3)));
		// Two quarter-note duplet members occupy three quarters.
		assertEquals(3 * NoteDuration.Tick.QUARTER,
				2 * DurationTiming.ticks(duration(NoteDuration.QUARTER, 0, 2, 3)));
	}

	@Test
	public void dotsComposeWithExplicitTupletRatio() {
		assertEquals(NoteDuration.Tick.QUARTER,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 1, 3, 2)));
		assertEquals(NoteDuration.Tick.QUARTER * 9 / 4,
				DurationTiming.ticks(duration(NoteDuration.QUARTER, 1, 2, 3)));
	}

	@Test
	public void sixtyFourthDupletUsesHalfUpTickRounding() {
		// 315 * 3/2 = 472.5 -> 473 under the shared rounding rule.
		assertEquals(473L, DurationTiming.ticks(duration(NoteDuration.SIXTY_FOURTH, 0, 2, 3)));
		assertEquals(210L, DurationTiming.ticks(duration(NoteDuration.SIXTY_FOURTH, 0, 3, 2)));
	}

}
