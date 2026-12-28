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

import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.PlayFrom;

public class TestPlaybackStartResolver {

	private static final List<Long> MEASURES = List.of(0L, 1000L, 2000L, 3000L, 4000L, 5000L);

	@Test
	public void beginningAlwaysStartsAtZero() {
		assertEquals(0, PlaybackStartResolver.resolve(PlayFrom.BEGINNING, 2500, MEASURES));
	}

	@Test
	public void insertionPointStartsAtInsertionTick() {
		assertEquals(2500, PlaybackStartResolver.resolve(PlayFrom.INSERTION_POINT, 2500, MEASURES));
	}

	@Test
	public void currentMeasureStartsAtContainingMeasure() {
		assertEquals(2000, PlaybackStartResolver.resolve(PlayFrom.CURRENT_MEASURE, 2500, MEASURES));
		assertEquals(2000, PlaybackStartResolver.resolve(PlayFrom.CURRENT_MEASURE, 2000, MEASURES));
	}

	@Test
	public void measuresBackCountBackFromCurrentMeasure() {
		assertEquals(3000, PlaybackStartResolver.resolve(PlayFrom.ONE_MEASURE_BACK, 4500, MEASURES));
		assertEquals(2000, PlaybackStartResolver.resolve(PlayFrom.TWO_MEASURES_BACK, 4500, MEASURES));
		assertEquals(1000, PlaybackStartResolver.resolve(PlayFrom.THREE_MEASURES_BACK, 4500, MEASURES));
	}

	@Test
	public void measuresBackClampAtBeginning() {
		assertEquals(0, PlaybackStartResolver.resolve(PlayFrom.THREE_MEASURES_BACK, 1500, MEASURES));
		assertEquals(0, PlaybackStartResolver.resolve(PlayFrom.CURRENT_MEASURE, 500, List.of(1000L, 2000L)));
		assertEquals(0, PlaybackStartResolver.resolve(PlayFrom.CURRENT_MEASURE, 500, List.of()));
	}

}
