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
import static org.junit.Assert.fail;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestPrintDocumentPrintable {

	@Test
	public void rendersPortraitAndLandscapePagesIntoPrinterGraphics() throws Exception {
		final Score score = score();
		final PrintSettings portraitSettings = settings(score, 450.0, 600.0, PageOrientation.PORTRAIT, 96, 1.0);
		final PrintDocument portraitDoc = compose(score, portraitSettings);
		final PrintDocumentPrintable portrait = new PrintDocumentPrintable(portraitDoc, portraitSettings);
		final PageFormat portraitFormat = PrintablePageFormat.createPageFormat(portraitSettings);
		assertEquals(450.0, portraitFormat.getWidth(), 0.01);
		assertEquals(600.0, portraitFormat.getHeight(), 0.01);
		final BufferedImage portraitImage = render(portrait, portraitFormat, 0);
		assertEquals((int) Math.ceil(portraitFormat.getWidth()), portraitImage.getWidth());
		assertEquals((int) Math.ceil(portraitFormat.getHeight()), portraitImage.getHeight());
		assertEquals(Color.WHITE.getRGB(), portraitImage.getRGB(0, 0));
		assertTrue(countNonWhite(portraitImage) > 0);
		assertEquals(Printable.NO_SUCH_PAGE, portrait.print(null, portraitFormat, 1));
		final BufferedImage portraitImage2 = render(portrait, portraitFormat, 0);
		assertEquals(countNonWhite(portraitImage), countNonWhite(portraitImage2));

		final PrintSettings landscapeSettings = settings(score, 450.0, 600.0, PageOrientation.LANDSCAPE, 96, 1.0);
		final PrintDocument landscapeDoc = compose(score, landscapeSettings);
		final PrintDocumentPrintable landscape = new PrintDocumentPrintable(landscapeDoc, landscapeSettings);
		final PageFormat landscapeFormat = PrintablePageFormat.createPageFormat(landscapeSettings);
		assertEquals(600.0, landscapeFormat.getWidth(), 0.01);
		assertEquals(450.0, landscapeFormat.getHeight(), 0.01);
		assertEquals(PageFormat.LANDSCAPE, landscapeFormat.getOrientation());
		final BufferedImage landscapeImage = render(landscape, landscapeFormat, 0);
		assertTrue(countNonWhite(landscapeImage) > 0);
		assertEquals(Color.WHITE.getRGB(), landscapeImage.getRGB(0, 0));
	}

	@Test
	public void honorsPrintDpiAndScaleMapping() throws Exception {
		final Score score = score();
		final PrintSettings settings = settings(score, 300.0, 400.0, PageOrientation.PORTRAIT, 150, 0.5);
		final PrintDocument document = compose(score, settings);
		final PrintDocumentPrintable printable = new PrintDocumentPrintable(document, settings);
		final PageFormat format = PrintablePageFormat.createPageFormat(settings);
		assertEquals(300.0, format.getWidth(), 0.01);
		assertEquals(400.0, format.getHeight(), 0.01);
		final BufferedImage image = render(printable, format, 0);
		assertTrue(countNonWhite(image) > 0);
		assertEquals(Color.WHITE.getRGB(), image.getRGB(0, 0));
	}

	@Test
	public void cancelledPrintableThrowsPrinterException() throws Exception {
		final Score score = score();
		final PrintSettings settings = settings(score, 450.0, 600.0, PageOrientation.PORTRAIT, 96, 1.0);
		final PrintDocument document = compose(score, settings);
		final PrintDocumentPrintable printable = new PrintDocumentPrintable(document, settings, () -> true);
		try {
			printable.print(new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB).createGraphics(),
					PrintablePageFormat.createPageFormat(settings), 0);
			fail("expected PrinterException");
		} catch (final PrinterException expected) {
			assertTrue(expected.getMessage().contains("cancelled"));
		}
	}

	@Test
	public void pageFormatPreservesPrinterImageableMarginsAndDetectsOverlap() {
		final Score score = score();
		final PrintSettings zeroMargins = settings(score, 595.275590551, 841.889763779, PageOrientation.PORTRAIT, 96,
				1.0);
		final PageFormat printerDefault = new PageFormat();
		final Paper printerPaper = new Paper();
		printerPaper.setSize(612.0, 792.0);
		printerPaper.setImageableArea(18.0, 36.0, 576.0, 720.0);
		printerDefault.setPaper(printerPaper);
		final PageFormat format = PrintablePageFormat.createPageFormat(zeroMargins, printerDefault);
		assertEquals(18.0, format.getImageableX(), 0.01);
		assertEquals(36.0, format.getImageableY(), 0.01);
		assertEquals(595.275590551 - 36.0, format.getImageableWidth(), 0.01);
		assertEquals(841.889763779 - 72.0, format.getImageableHeight(), 0.01);
		assertTrue(PrintablePageFormat.isContentOutsideImageable(zeroMargins, format));

		final PageSetup margins = score.getProperties().getPageSetup().copy();
		margins.getMargins().setLeft(2f);
		margins.getMargins().setRight(2f);
		margins.getMargins().setTop(2f);
		margins.getMargins().setBottom(2f);
		final PrintSettings inside = new PrintSettings(margins, zeroMargins.getPaperFormat(), List.of(0),
				1.0);
		assertFalse(PrintablePageFormat.isContentOutsideImageable(inside, format));
	}

	@Test
	public void scalesContentIntoPrinterImageableAreaWhenClipped() throws Exception {
		final Score score = score();
		final PrintSettings settings = settings(score, 595.275590551, 841.889763779, PageOrientation.PORTRAIT, 96,
				1.0);
		final PageFormat printerDefault = new PageFormat();
		final Paper printerPaper = new Paper();
		printerPaper.setSize(595.275590551, 841.889763779);
		printerPaper.setImageableArea(72.0, 72.0, 451.275590551, 697.889763779);
		printerDefault.setPaper(printerPaper);
		final PageFormat format = PrintablePageFormat.createPageFormat(settings, printerDefault);
		assertTrue(PrintablePageFormat.isContentOutsideImageable(settings, format));
		final PrintablePageFormat.PageTransform transform = PrintablePageFormat.computePageTransform(settings,
				format);
		assertTrue(transform.scale() < 1.0);
		final PrintDocument document = compose(score, settings);
		final PrintDocumentPrintable printable = new PrintDocumentPrintable(document, settings);
		final BufferedImage image = new BufferedImage((int) Math.ceil(format.getWidth()),
				(int) Math.ceil(format.getHeight()), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, image.getWidth(), image.getHeight());
			g2.clipRect(72, 72, 452, 698);
			assertEquals(Printable.PAGE_EXISTS, printable.print(g2, format, 0));
		} finally {
			g2.dispose();
		}
		assertTrue(countNonWhite(image) > 0);
		final int[] bounds = inkBounds(image);
		assertTrue(bounds[0] >= 72);
		assertTrue(bounds[1] >= 72);
		assertTrue(bounds[2] <= 72 + 451);
		assertTrue(bounds[3] <= 72 + 697);
		assertTrue(inkInRegion(image, 72, 72, 110, 110) > 0);
	}

	private static int[] inkBounds(final BufferedImage image) {
		final int white = Color.WHITE.getRGB();
		int minX = image.getWidth();
		int minY = image.getHeight();
		int maxX = -1;
		int maxY = -1;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) != white) {
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}
		return new int[] { minX, minY, maxX, maxY };
	}

	private static int inkInRegion(final BufferedImage image, final int x0, final int y0, final int x1,
			final int y1) {
		final int white = Color.WHITE.getRGB();
		int count = 0;
		for (int y = y0; y < Math.min(y1, image.getHeight()); y++) {
			for (int x = x0; x < Math.min(x1, image.getWidth()); x++) {
				if (image.getRGB(x, y) != white) {
					count++;
				}
			}
		}
		return count;
	}

	private static BufferedImage render(final PrintDocumentPrintable printable, final PageFormat format,
			final int pageIndex) throws PrinterException {
		final BufferedImage image = new BufferedImage((int) Math.ceil(format.getWidth()),
				(int) Math.ceil(format.getHeight()), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			assertEquals(Printable.PAGE_EXISTS, printable.print(g2, format, pageIndex));
		} finally {
			g2.dispose();
		}
		return image;
	}

	private static PrintDocument compose(final Score score, final PrintSettings settings) {
		final PrintView view = new PrintViewBuilder().build(new ApplicationContext(), score,
				settings.getStaffZoom());
		final MeasureIndex index = MeasureIndex.build(view);
		return PageComposer.compose(view, index, settings);
	}

	private static PrintSettings settings(final Score score, final double widthPoints, final double heightPoints,
			final PageOrientation orientation, final int dpi, final double scale) {
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, heightPoints, orientation, dpi);
		return PrintSettings.forScore(score, paper, scale);
	}

	private static Score score() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		staff.addElement(new Bar());
		staff.addElement(note());
		staff.addElement(new Bar());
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

	private static int countNonWhite(final BufferedImage image) {
		final int white = Color.WHITE.getRGB();
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) != white) {
					count++;
				}
			}
		}
		return count;
	}

}
