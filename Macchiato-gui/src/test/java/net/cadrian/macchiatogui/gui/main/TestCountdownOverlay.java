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
package net.cadrian.macchiatogui.gui.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.Test;

public class TestCountdownOverlay {

	@Test
	public void alphaFadesProgressivelyAndFinalTickFadesOut() {
		final CountdownSnapshot early = new CountdownSnapshot(3, 0.0, CountdownQuality.RICH);
		final CountdownSnapshot middle = new CountdownSnapshot(3, 0.5, CountdownQuality.RICH);
		final CountdownSnapshot late = new CountdownSnapshot(3, 1.0, CountdownQuality.RICH);
		assertEquals(0.95, CountdownOverlay.alphaFor(early), 0.001);
		assertEquals(0.65, CountdownOverlay.alphaFor(middle), 0.001);
		assertEquals(0.35, CountdownOverlay.alphaFor(late), 0.001);

		final CountdownSnapshot finalStart = new CountdownSnapshot(1, 0.0, CountdownQuality.RICH);
		final CountdownSnapshot finalMiddle = new CountdownSnapshot(1, 0.5, CountdownQuality.RICH);
		final CountdownSnapshot finalEnd = new CountdownSnapshot(1, 1.0, CountdownQuality.RICH);
		assertEquals(1.0, CountdownOverlay.alphaFor(finalStart), 0.001);
		assertEquals(0.5, CountdownOverlay.alphaFor(finalMiddle), 0.001);
		assertEquals(0.0, CountdownOverlay.alphaFor(finalEnd), 0.001);
	}

	@Test
	public void scalePopsAtTickStartAndDropsForReducedQuality() {
		final CountdownSnapshot start = new CountdownSnapshot(3, 0.0, CountdownQuality.RICH);
		final CountdownSnapshot settled = new CountdownSnapshot(3, 0.5, CountdownQuality.RICH);
		final CountdownSnapshot reduced = new CountdownSnapshot(3, 0.0, CountdownQuality.REDUCED);
		final CountdownSnapshot minimal = new CountdownSnapshot(3, 0.0, CountdownQuality.MINIMAL);
		assertEquals(1.08, CountdownOverlay.scaleFor(start), 0.001);
		assertEquals(1.0, CountdownOverlay.scaleFor(settled), 0.001);
		assertEquals(1.0, CountdownOverlay.scaleFor(reduced), 0.001);
		assertEquals(1.0, CountdownOverlay.scaleFor(minimal), 0.001);
	}

	@Test
	public void paintsCachedSpriteOffscreenForNormalAndLargeCounts() {
		final CountdownOverlay overlay = new CountdownOverlay();
		assertFalse(overlay.contains(10, 10));
		overlay.setSize(800, 600);
		final long[] paintNanos = { 0L };
		overlay.setPaintReporter(nanos -> paintNanos[0] = nanos);
		overlay.showCountdown();

		overlay.updateCountdown(new CountdownSnapshot(4, 0.0, CountdownQuality.RICH));
		final BufferedImage image = render(overlay);
		assertTrue(countNonTransparentPixels(image) > 0);
		assertTrue(paintNanos[0] > 0L);

		// Large counts fit without exceptions even in a small overlay.
		overlay.setSize(300, 200);
		overlay.updateCountdown(new CountdownSnapshot(999, 0.5, CountdownQuality.REDUCED));
		final BufferedImage small = render(overlay);
		assertTrue(countNonTransparentPixels(small) > 0);

		overlay.updateCountdown(new CountdownSnapshot(1, 1.0, CountdownQuality.MINIMAL));
		final BufferedImage faded = render(overlay);
		assertEquals(0, countNonTransparentPixels(faded));

		overlay.hideCountdown();
		assertFalse(overlay.isVisible());
		final BufferedImage hidden = render(overlay);
		assertEquals(0, countNonTransparentPixels(hidden));
	}

	private static BufferedImage render(final CountdownOverlay overlay) {
		final BufferedImage image = new BufferedImage(overlay.getWidth(), overlay.getHeight(),
				BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = image.createGraphics();
		try {
			overlay.paint(g);
		} finally {
			g.dispose();
		}
		return image;
	}

	private static int countNonTransparentPixels(final BufferedImage image) {
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) != 0) {
					count++;
				}
			}
		}
		return count;
	}

}
