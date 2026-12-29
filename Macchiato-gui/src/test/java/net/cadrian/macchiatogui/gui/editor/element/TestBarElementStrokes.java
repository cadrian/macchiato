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
package net.cadrian.macchiatogui.gui.editor.element;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;

public class TestBarElementStrokes {

	private static BarElement bar(final BarStyle style) {
		final Bar bar = new Bar();
		bar.setStyle(style);
		return new BarElement(0, new ApplicationContext().getMusicFont(), bar);
	}

	@Test
	public void singleBarHasOneStrokeAtGlyphOrigin() {
		final BarElement bar = bar(BarStyle.SINGLE);
		final List<double[]> strokes = bar.getVerticalStrokes(35.0);
		assertEquals(1, strokes.size());
		// barlineSingle ink starts at the glyph origin
		assertTrue(strokes.get(0)[0] >= -0.5 && strokes.get(0)[0] <= 0.5);
		// ~0.144 staff space wide
		assertTrue(strokes.get(0)[1] > 0.5);
		assertTrue(strokes.get(0)[1] < 3.0);
	}

	@Test
	public void finalBarHasTwoStrokes() {
		final BarElement bar = bar(BarStyle.SECTION_CLOSE);
		final List<double[]> strokes = bar.getVerticalStrokes(35.0);
		assertEquals(2, strokes.size());
		// thin stroke first, then the thick one, separated by a gap
		assertTrue(strokes.get(0)[1] < strokes.get(1)[0]);
		final double thinWidth = strokes.get(0)[1] - strokes.get(0)[0];
		final double thickWidth = strokes.get(1)[1] - strokes.get(1)[0];
		assertTrue(thickWidth > thinWidth);
	}

	@Test
	public void repeatBarDotsAreNotStrokes() {
		final BarElement bar = bar(BarStyle.MASTER_REPEAT_OPEN);
		final List<double[]> strokes = bar.getVerticalStrokes(35.0);
		// repeatLeft = thin + thick vertical lines + 2 dots; only the lines
		// span the whole staff height
		assertEquals(2, strokes.size());
	}

	@Test
	public void barlineVerticalScaleFollowsStaffLineCount() {
		assertEquals(1.0, BarElement.staffHeightScale(5), 1e-9);
		assertEquals(0.5, BarElement.staffHeightScale(3), 1e-9);
		assertEquals(0.75, BarElement.staffHeightScale(4), 1e-9);
		assertEquals(1.25, BarElement.staffHeightScale(6), 1e-9);
	}

	@Test
	public void brokenBarIsDetected() {
		assertTrue(bar(BarStyle.BROKEN_SINGLE).isBrokenBarline(35.0));
		assertTrue(bar(BarStyle.BROKEN_DOUBLE).isBrokenBarline(35.0));
		assertFalse(bar(BarStyle.SINGLE).isBrokenBarline(35.0));
		assertFalse(bar(BarStyle.SECTION_CLOSE).isBrokenBarline(35.0));
		assertFalse(bar(BarStyle.MASTER_REPEAT_OPEN).isBrokenBarline(35.0));
	}

}
