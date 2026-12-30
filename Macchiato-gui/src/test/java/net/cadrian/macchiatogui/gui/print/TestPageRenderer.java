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
package net.cadrian.macchiatogui.gui.print;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

public class TestPageRenderer {

	private static final double PRINT_ZOOM = 35.0;
	private static final int DPI = 96;

	@Test
	public void paintsWhitePageWithInkAndFixedPrintColors() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		final Note colored = note();
		colored.setColor("2");
		staff.addElement(colored);
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintDocument doc = compose(score, 500.0, 700.0);
		final PrintPage page = doc.getPages().get(0);
		final BufferedImage image = render(page, settings(score, 500.0, 700.0));
		assertEquals((int) Math.ceil(page.width()), image.getWidth());
		assertEquals((int) Math.ceil(page.height()), image.getHeight());
		assertEquals(Color.WHITE.getRGB(), image.getRGB(0, 0));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(image.getWidth() - 1, image.getHeight() - 1));
		assertTrue(countPixels(image, PrintColorPalette.resolve("2")) > 0);
		assertEquals(0, countPixels(image, ThemeColor.HIGHLIGHT_2.getColor()));
		assertTrue(countNonWhite(image) > 0);
	}

	@Test
	public void printsStaffLineColorViaFixedPrintPalette() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.getProperties().setColor("Highlight 2");
		staff.addElement(new Clef());
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintDocument doc = compose(score, 600.0, 800.0);
		final PrintPage page = doc.getPages().get(0);
		final BufferedImage image = render(page, settings(score, 600.0, 800.0));
		assertTrue(countPixels(image, PrintColorPalette.resolve("2")) > 0);
		assertEquals(0, countPixels(image, ThemeColor.HIGHLIGHT_2.getColor()));
	}

	@Test
	public void rendersMultiplePagesWithTitleAndPageNumber() {
		final Score score = forcedSystemsScore(4);
		final SongInfo info = score.getProperties().getSongInfo();
		info.setTitle("My Title");
		info.setAuthor("Composer");
		info.setCopyright1("Copyright 1");
		score.getProperties().getPageSetup().setTitlePage(true);
		score.getProperties().getPageSetup().setPageNumbers(1);
		final PrintSettings tallSettings = settings(score, 1200.0, 10000.0);
		final PrintDocument tall = compose(score, tallSettings);
		final PrintSystem firstTall = tall.getPages().get(0).systems().get(0);
		final double height = firstTall.height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (firstTall.y() + height);
		final double pageHeight = height + gap + height + gap * 2.0;
		final PrintSettings settings = settings(score, 1200.0, pageHeight);
		final PrintDocument doc = compose(score, settings);
		assertTrue(doc.getPageCount() >= 2);
		for (int i = 0; i < doc.getPageCount(); i++) {
			final PrintPage page = doc.getPages().get(i);
			final BufferedImage image = render(page, settings);
			assertEquals((int) Math.ceil(page.width()), image.getWidth());
			assertEquals((int) Math.ceil(page.height()), image.getHeight());
			assertEquals(Color.WHITE.getRGB(), image.getRGB(0, 0));
			assertTrue(countNonWhite(image) > 0);
		}
	}

	@Test
	public void rendersLayeredStavesAndSkipsHiddenStaves() {
		final Score score = new Score("test");
		final Staff upper = new Staff();
		upper.getProperties().setBoundaryTop(18);
		upper.getProperties().setBoundaryBottom(18);
		upper.addElement(new Clef());
		upper.getProperties().getWithNextStaff().setLayer(true);
		final Note upperNote = note();
		upperNote.setColor("2");
		upper.addElement(upperNote);
		upper.addElement(new Bar());
		final Staff lower = new Staff();
		lower.getProperties().setBoundaryTop(18);
		lower.getProperties().setBoundaryBottom(18);
		lower.addElement(new Clef());
		final Note lowerNote = note();
		lowerNote.setColor("3");
		lower.addElement(lowerNote);
		lower.addElement(new Bar());
		final Staff hidden = new Staff();
		hidden.getProperties().setVisible(false);
		hidden.addElement(new Clef());
		final Note hiddenNote = note();
		hiddenNote.setColor("4");
		hidden.addElement(hiddenNote);
		hidden.addElement(new Bar());
		score.addStaff(upper);
		score.addStaff(lower);
		score.addStaff(hidden);
		final PrintDocument doc = compose(score, 700.0, 900.0);
		final PrintPage page = doc.getPages().get(0);
		final BufferedImage image = render(page, settings(score, 700.0, 900.0));
		assertTrue(countNonWhite(image) > 0);
		assertTrue(countPixels(image, PrintColorPalette.resolve("3")) > 0);
		assertEquals(0, countPixels(image, PrintColorPalette.resolve("4")));
		assertEquals(0, countPixels(image, ThemeColor.HIGHLIGHT_2.getColor()));
	}

	@Test
	public void rendersSystemStartStateAndCrossSystemSlurStubWithoutCrash() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		final Note slurred = note();
		slurred.setSlur(true);
		staff.addElement(slurred);
		final Bar forced = new Bar();
		forced.setSysBreak(true);
		staff.addElement(forced);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintSettings settings = settings(score, 1500.0, 2000.0);
		final PrintDocument doc = compose(score, settings);
		final PrintPage page = doc.getPages().get(0);
		assertEquals(2, page.systems().size());
		final BufferedImage image = render(page, settings);
		assertTrue(countNonWhite(image) > 0);
		final PrintSystem system2 = page.systems().get(1);
		final int x0 = (int) Math.max(0, system2.contentX());
		final int y0 = (int) Math.max(0, system2.y());
		final int x1 = Math.min(image.getWidth(), x0 + (int) (PRINT_ZOOM * 4));
		final int y1 = Math.min(image.getHeight(), y0 + (int) system2.height());
		assertTrue("system start should paint", countNonWhiteRegion(image, x0, y0, x1, y1) > 0);
	}

	private static PrintDocument compose(final Score score, final double widthPixels, final double heightPixels) {
		final PrintSettings settings = settings(score, widthPixels, heightPixels);
		return compose(score, settings);
	}

	private static PrintDocument compose(final Score score, final PrintSettings settings) {
		final PrintView view = new PrintViewBuilder().build(new ApplicationContext(), score, PRINT_ZOOM);
		final MeasureIndex index = MeasureIndex.build(view);
		return PageComposer.compose(view, index, settings);
	}

	private static BufferedImage render(final PrintPage page, final PrintSettings settings) {
		final BufferedImage image = new BufferedImage((int) Math.ceil(page.width()),
				(int) Math.ceil(page.height()), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			PageRenderer.paintPage(g2, page, settings);
		} finally {
			g2.dispose();
		}
		return image;
	}

	private static PrintSettings settings(final Score score, final double widthPixels, final double heightPixels) {
		final double widthPoints = widthPixels * 72.0 / DPI;
		final double heightPoints = heightPixels * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, heightPoints,
				PageOrientation.PORTRAIT, DPI);
		return PrintSettings.forScore(score, paper, 1.0);
	}

	private static Score forcedSystemsScore(final int measures) {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.setName("Staff");
		staff.addElement(new Clef());
		for (int m = 0; m < measures; m++) {
			staff.addElement(note());
			final Bar bar = new Bar();
			if (m < measures - 1) {
				bar.setSysBreak(true);
			}
			staff.addElement(bar);
		}
		score.addStaff(staff);
		return score;
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

	private static int countPixels(final BufferedImage image, final Color color) {
		final int rgb = color.getRGB();
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) == rgb) {
					count++;
				}
			}
		}
		return count;
	}

	private static int countNonWhite(final BufferedImage image) {
		return countNonWhiteRegion(image, 0, 0, image.getWidth(), image.getHeight());
	}

	private static int countNonWhiteRegion(final BufferedImage image, final int x0, final int y0, final int x1,
			final int y1) {
		final int white = Color.WHITE.getRGB();
		int count = 0;
		for (int y = Math.max(0, y0); y < Math.min(image.getHeight(), y1); y++) {
			for (int x = Math.max(0, x0); x < Math.min(image.getWidth(), x1); x++) {
				if (image.getRGB(x, y) != white) {
					count++;
				}
			}
		}
		return count;
	}

}
