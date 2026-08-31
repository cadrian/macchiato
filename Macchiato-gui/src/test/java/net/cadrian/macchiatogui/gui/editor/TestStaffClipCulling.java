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

public class TestStaffClipCulling {

	@Test
	public void skipsElementLeftOfClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertFalse(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void beamMemberLeftOfClipStillNeeded() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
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
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 500, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void staffLineTileRange() {
		final double start = PlayHighlight.staffLineTileStart(50, 20, 10);
		Assert.assertEquals(50, start, 1e-9);

		final double end = PlayHighlight.staffLineTileEnd(90, 20);
		Assert.assertEquals(110, end, 1e-9);
	}

	@Test
	public void elementNeededWhenIntersectingClip() {
		final Rectangle clip = new Rectangle(100, 0, 50, 100);
		Assert.assertTrue(PlayHighlight.elementNeeded(90, 110, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(120, 140, Double.NaN, Double.NaN, clip));
		Assert.assertTrue(PlayHighlight.elementNeeded(140, 160, Double.NaN, Double.NaN, clip));
	}

	@Test
	public void clipNullMeansNeeded() {
		Assert.assertTrue(PlayHighlight.elementNeeded(10, 30, Double.NaN, Double.NaN, null));
	}

}
