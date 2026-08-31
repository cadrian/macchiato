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
package net.cadrian.macchiatogui.gui.editor;

import java.awt.Rectangle;

import org.junit.Assert;
import org.junit.Test;

public class TestPlayHighlight {

	@Test
	public void noteOnDirtiesOnlyThatNote() {
		final double x0 = 100, x1 = 130;
		final Rectangle dirty = PlayHighlight.dirtyRect(x0, x1, 50, 40, 5);
		Assert.assertEquals(95, dirty.x);
		Assert.assertEquals(50, dirty.y);
		Assert.assertEquals(40, dirty.width);
		Assert.assertEquals(40, dirty.height);
		// B at x=200 should not be covered
		final Rectangle b = PlayHighlight.dirtyRect(200, 230, 50, 40, 5);
		Assert.assertFalse(dirty.intersects(b));
	}

	@Test
	public void noteOffDirtiesThatNote() {
		final double x0 = 100, x1 = 130;
		final Rectangle dirty = PlayHighlight.dirtyRect(x0, x1, 50, 40, 5);
		Assert.assertEquals(95, dirty.x);
		Assert.assertEquals(50, dirty.y);
		Assert.assertEquals(40, dirty.width);
		Assert.assertEquals(40, dirty.height);
	}

	@Test
	public void tempoOrCcDoesNotDirty() {
		// No flipped elements → null
		Assert.assertNull(PlayHighlight.union(null, null));
	}

	@Test
	public void beamGroupExpandsDirtyX() {
		// Simulate a beam group spanning x=50..200
		final double firstLeft = 50, lastRight = 200;
		final Rectangle dirty = PlayHighlight.dirtyRect(firstLeft, lastRight, 50, 40, 5);
		Assert.assertTrue(dirty.x <= 45);
		Assert.assertTrue(dirty.x + dirty.width >= 205);
	}

	@Test
	public void stopPlayingDirtiesAllActive() {
		final Rectangle a = PlayHighlight.dirtyRect(100, 130, 50, 40, 5);
		final Rectangle b = PlayHighlight.dirtyRect(200, 230, 50, 40, 5);
		final Rectangle union = PlayHighlight.union(a, b);
		Assert.assertEquals(95, union.x);
		// a: [95,135], b: [195,235] → union [95,235] width=140
		Assert.assertEquals(140, union.width);
	}

	@Test
	public void elementNeededWhenIntersectingClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.elementNeeded(90, 110, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(120, 140, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(140, 160, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void skipsElementLeftOfClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertFalse(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void beamMemberLeftOfClipStillNeeded() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		// Element at x=10 but beam group spans to x=120
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 30, 10, 120, clip));
	}

	@Test
	public void elementRightOfClipCanBreak() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.canBreak(200, Double.NaN, clip));
	}

	@Test
	public void spanningRestNeededWhenClipInMiddle() {
		final Rectangle clip = new Rectangle(200, 0, 50, 100);
		// getDrawMaxX = 500, so span is [10, 500]
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 500, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void staffLineTileRange() {
		// clipLocalX = 50, tileWidth = 20, marginStart = 10
		final double start = PlayHighlight.staffLineTileStart(50, 20, 10);
		Assert.assertEquals(50, start, 1e-9); // 10 + 2*20 = 50

		final double end = PlayHighlight.staffLineTileEnd(90, 20);
		Assert.assertEquals(110, end, 1e-9);
	}

	@Test
	public void staffLineTileStartBeforeMargin() {
		final double start = PlayHighlight.staffLineTileStart(5, 20, 10);
		Assert.assertEquals(10, start, 1e-9);
	}

	@Test
	public void unionNullFirst() {
		final Rectangle b = new Rectangle(10, 20, 30, 40);
		Assert.assertSame(b, PlayHighlight.union(null, b));
	}

	@Test
	public void unionNullSecond() {
		final Rectangle a = new Rectangle(10, 20, 30, 40);
		Assert.assertSame(a, PlayHighlight.union(a, null));
	}

	@Test
	public void unionBothNonNull() {
		final Rectangle a = new Rectangle(10, 20, 30, 40);
		final Rectangle b = new Rectangle(50, 60, 30, 40);
		final Rectangle u = PlayHighlight.union(a, b);
		Assert.assertEquals(10, u.x);
		Assert.assertEquals(20, u.y);
		Assert.assertEquals(70, u.width);
		Assert.assertEquals(80, u.height);
	}

	@Test
	public void clipNullMeansNeeded() {
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, null));
	}

	@Test
	public void clipNullCanBreakFalse() {
		Assert.assertFalse(PlayHighlight.canBreak(200, Double.NaN, null));
	}

}
