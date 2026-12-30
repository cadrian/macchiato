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

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import org.junit.Test;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class TestToolbarNoteIcons {

	private static final class IconComponent extends Component {
		private static final long serialVersionUID = 1L;

		IconComponent(final boolean enabled) {
			setForeground(Color.BLUE);
			setEnabled(enabled);
		}
	}

	private static final class PixelBounds {
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = -1;
		int maxY = -1;

		void include(final int x, final int y) {
			minX = Math.min(minX, x);
			minY = Math.min(minY, y);
			maxX = Math.max(maxX, x);
			maxY = Math.max(maxY, y);
		}

		boolean isEmpty() {
			return maxX < minX;
		}
	}

	@Test
	public void standardNoteheadMatchesStemDirectionNoteSizeAndPlacement() {
		final MusicFont musicFont = new MusicFont();
		final BufferedImage stemImage = render(new StemDirectionIcon(musicFont, StemDirection.UP), true);
		final BufferedImage headImage = render(new NoteheadIcon(musicFont, NoteheadShape.STANDARD), true);

		final PixelBounds stemNotehead = bounds(stemImage, false, true);
		final PixelBounds headNotehead = bounds(headImage, true, false);
		assertFalse(stemNotehead.isEmpty());
		assertEquals(stemNotehead.minX, headNotehead.minX);
		assertEquals(stemNotehead.maxX, headNotehead.maxX);
		assertEquals(stemNotehead.minY, headNotehead.minY);
		assertEquals(stemNotehead.maxY, headNotehead.maxY);
	}

	@Test
	public void everyShapeRendersAHeadAndStem() {
		final MusicFont musicFont = new MusicFont();
		for (final NoteheadShape shape : NoteheadShape.values()) {
			final BufferedImage image = render(new NoteheadIcon(musicFont, shape), true);
			final PixelBounds head = bounds(image, true, false);
			final PixelBounds stem = bounds(image, false, true);
			assertFalse("missing notehead for " + shape, head.isEmpty());
			assertFalse("missing stem for " + shape, stem.isEmpty());
			assertEquals(NoteGlyph.WIDTH, image.getWidth());
			assertEquals(NoteGlyph.HEIGHT, image.getHeight());
		}
	}

	@Test
	public void noteheadMenuHasThreeSectionsLabelsAndMnemonics() {
		final JPopupMenu menu = NoteheadMenu.create(new MusicFont(), shape -> {
		});
		final String[] expectedLabels = { "Standard", "X", "Harmonic (Open Diamond)", "Blank Space", null,
				"Non-pitched", "Diamond", null, "Shape 1 do", "Shape 2 re", "Shape 3 mi", "Shape 4 fa",
				"Shape 4 fa (alt)", "Shape 5 so", "Shape 6 la", "Shape 7 ti" };
		final char[] expectedMnemonics = { 'S', 'X', 'H', 'B', 0, 'N', 'D', 0, '1', '2', '3', '4', 'L', '5', '6',
				'7' };
		assertEquals(expectedLabels.length, menu.getComponentCount());
		for (int i = 0; i < expectedLabels.length; i++) {
			final Component component = menu.getComponent(i);
			if (expectedLabels[i] == null) {
				assertFalse("expected separator at " + i, component instanceof JMenuItem);
				continue;
			}
			assertTrue("expected menu item at " + i, component instanceof JMenuItem);
			final JMenuItem item = (JMenuItem) component;
			assertEquals(expectedLabels[i], item.getText());
			assertEquals(expectedMnemonics[i], (char) item.getMnemonic());
			final int expectedIndex = expectedLabels[i].toLowerCase()
					.indexOf(Character.toLowerCase(expectedMnemonics[i]));
			assertEquals(expectedIndex, item.getDisplayedMnemonicIndex());
		}
	}

	@Test
	public void doubleNoteheadIconsRenderTheSideDiamond() {
		final MusicFont musicFont = new MusicFont();
		final PixelBounds x = bounds(render(new NoteheadIcon(musicFont, NoteheadShape.X), true), true, false);
		final PixelBounds nonPitched = bounds(
				render(new NoteheadIcon(musicFont, NoteheadShape.NON_PITCHED), true), true, false);
		final PixelBounds harmonic = bounds(
				render(new NoteheadIcon(musicFont, NoteheadShape.HARMONIC), true), true, false);
		final PixelBounds diamond = bounds(
				render(new NoteheadIcon(musicFont, NoteheadShape.DIAMOND), true), true, false);
		assertTrue(nonPitched.minX < x.minX);
		assertTrue(nonPitched.minY < x.minY);
		assertTrue(diamond.minX < harmonic.minX);
		assertTrue(diamond.minY < harmonic.minY);
	}

	@Test
	public void altFaStemGoesDown() {
		final MusicFont musicFont = new MusicFont();
		final BufferedImage image = render(new NoteheadIcon(musicFont, NoteheadShape.FA_ALT), true);
		final PixelBounds head = bounds(image, true, false);
		final PixelBounds stem = bounds(image, false, true);
		assertTrue(stem.minY > head.minY);
		assertTrue(stem.maxY > head.maxY);
	}

	@Test
	public void blankNoteheadIsAContourNotAFilledHead() {
		final MusicFont musicFont = new MusicFont();
		final BufferedImage blank = render(new NoteheadIcon(musicFont, NoteheadShape.BLANK), true);
		final BufferedImage standard = render(new NoteheadIcon(musicFont, NoteheadShape.STANDARD), true);
		assertTrue(redPixels(blank) < redPixels(standard));
	}

	@Test
	public void disabledIconUsesNoRedInk() {
		final MusicFont musicFont = new MusicFont();
		final BufferedImage image = render(new NoteheadIcon(musicFont, NoteheadShape.STANDARD), false);
		assertEquals(0, redPixels(image));
	}

	private static BufferedImage render(final Icon icon, final boolean enabled) {
		final BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(),
				BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setColor(new Color(240, 240, 240));
		g2.fillRect(0, 0, image.getWidth(), image.getHeight());
		icon.paintIcon(new IconComponent(enabled), g2, 0, 0);
		g2.dispose();
		return image;
	}

	private static PixelBounds bounds(final BufferedImage image, final boolean red, final boolean black) {
		final PixelBounds result = new PixelBounds();
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				final Color color = new Color(image.getRGB(x, y), true);
				if (red && isRed(color) || black && isBlack(color)) {
					result.include(x, y);
				}
			}
		}
		return result;
	}

	private static int redPixels(final BufferedImage image) {
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (isRed(new Color(image.getRGB(x, y), true))) {
					count++;
				}
			}
		}
		return count;
	}

	private static boolean isRed(final Color color) {
		return color.getRed() > color.getGreen() + 20 && color.getRed() > color.getBlue() + 20;
	}

	private static boolean isBlack(final Color color) {
		return color.getBlue() > color.getRed() + 20 && color.getBlue() > color.getGreen() + 20;
	}
}
