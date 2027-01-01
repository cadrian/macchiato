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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestPdfExporter {

	@Test
	public void exportsVectorPdfWithMetadataPageSizeAndTitle() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final SongInfo info = score.getProperties().getSongInfo();
		info.setTitle("PDF Export Test");
		info.setAuthor("Composer");
		info.setLyricist("Lyricist");
		score.getProperties().getPageSetup().setTitlePage(true);

		final PaperFormat format = PaperFormat.custom("Test", 300.0, 200.0, PageOrientation.PORTRAIT, 150);
		final PrintSettings settings = PrintSettings.forScore(score, format, 1.0);
		final PrintDocument document = compose(score, settings);
		assertTrue(document.getPageCount() >= 1);
		final Path dir = Files.createTempDirectory("macchiato-pdf-test-");
		final Path target = dir.resolve("test.pdf");
		try {
			PdfExporter.export(document, settings, info.copy(), target);
			assertTrue(Files.exists(target));
			assertTrue(Files.size(target) > 0);
			try (Stream<Path> files = Files.list(dir)) {
				assertEquals(1, files.count());
			}
			try (PDDocument pdf = Loader.loadPDF(target.toFile())) {
				assertEquals(document.getPageCount(), pdf.getNumberOfPages());
				final PDPage page = pdf.getPage(0);
				final PDRectangle box = page.getMediaBox();
				assertEquals(300.0, box.getWidth(), 0.1);
				assertEquals(200.0, box.getHeight(), 0.1);
				assertEquals("PDF Export Test", pdf.getDocumentInformation().getTitle());
				assertEquals("Composer", pdf.getDocumentInformation().getAuthor());
				assertEquals("Lyricist", pdf.getDocumentInformation().getSubject());
				assertTrue(page.hasContents());
				assertTrue(new PDFTextStripper().getText(pdf).contains("PDF Export Test"));
				assertTrue(hasEmbeddedFont(page.getResources()));
				assertFalse(hasImageXObject(page.getResources()));
			}
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void exportsLandscapeWithMirroredPageNumbers() throws Exception {
		final Score score = forcedSystemsScore(6);
		score.getProperties().getPageSetup().setTitlePage(false);
		score.getProperties().getPageSetup().setPageNumbers(1);
		score.getProperties().getPageSetup().getMargins().setMirror(true);
		score.getProperties().getPageSetup().getMargins().setLeft(1.5f);
		score.getProperties().getPageSetup().getMargins().setRight(0.5f);
		score.getProperties().getPageSetup().getMargins().setTop(0.5f);
		score.getProperties().getPageSetup().getMargins().setBottom(0.5f);
		final PaperFormat format = PaperFormat.custom("Custom", 200.0, 300.0, PageOrientation.LANDSCAPE, 72);
		final PrintSettings settings = PrintSettings.forScore(score, format, 1.0);
		final PrintDocument document = compose(score, settings);
		assertTrue(document.getPageCount() >= 3);
		final Path dir = Files.createTempDirectory("macchiato-pdf-landscape-");
		final Path target = dir.resolve("landscape.pdf");
		try {
			PdfExporter.export(document, settings, score.getProperties().getSongInfo().copy(), target);
			try (PDDocument pdf = Loader.loadPDF(target.toFile())) {
				assertEquals(document.getPageCount(), pdf.getNumberOfPages());
				for (int i = 0; i < pdf.getNumberOfPages(); i++) {
					final PDRectangle box = pdf.getPage(i).getMediaBox();
					assertEquals(300.0, box.getWidth(), 0.1);
					assertEquals(200.0, box.getHeight(), 0.1);
				}
				final PDFRenderer renderer = new PDFRenderer(pdf);
				// page 2 (verso): left page number; page 3 (recto): right page number
				final BufferedImage page2 = renderer.renderImageWithDPI(1, 72);
				final BufferedImage page3 = renderer.renderImageWithDPI(2, 72);
				final int page2Left = countDark(page2, 0, 30, page2.getWidth() / 2, 10);
				final int page2Right = countDark(page2, page2.getWidth() / 2, 30, page2.getWidth() / 2, 10);
				final int page3Left = countDark(page3, 0, 30, page3.getWidth() / 2, 10);
				final int page3Right = countDark(page3, page3.getWidth() / 2, 30, page3.getWidth() / 2, 10);
				assertTrue(page2Left > 0);
				assertTrue(page2Left > page2Right);
				assertTrue(page3Right > 0);
				assertTrue(page3Right > page3Left);
			}
		} finally {
			deleteRecursively(dir);
		}
	}

	@Test
	public void exportsOnlyVisibleStaves() throws Exception {
		final Score score = new Score("test");
		final Staff visible = new Staff();
		visible.addElement(new Clef());
		visible.addElement(note());
		visible.addElement(new Bar());
		score.addStaff(visible);
		final Staff hidden = new Staff();
		hidden.getProperties().setVisible(false);
		hidden.addElement(new Clef());
		final Note redNote = note();
		redNote.setColor("2");
		hidden.addElement(redNote);
		final Bar forced = new Bar();
		forced.setSysBreak(true);
		hidden.addElement(forced);
		hidden.addElement(redNote);
		final Note redNote2 = note();
		redNote2.setColor("2");
		hidden.addElement(redNote2);
		hidden.addElement(new Bar());
		score.addStaff(hidden);
		final PaperFormat format = PaperFormat.custom("Test", 300.0, 200.0, PageOrientation.PORTRAIT, 100);
		final PrintSettings settings = PrintSettings.forScore(score, format, 1.0);
		final PrintDocument document = compose(score, settings);
		final Path dir = Files.createTempDirectory("macchiato-pdf-visible-");
		final Path target = dir.resolve("visible.pdf");
		try {
			PdfExporter.export(document, settings, score.getProperties().getSongInfo().copy(), target);
			try (PDDocument pdf = Loader.loadPDF(target.toFile())) {
				final BufferedImage image = new PDFRenderer(pdf).renderImageWithDPI(0, 100);
				int red = 0;
				int dark = 0;
				for (int y = 0; y < image.getHeight(); y++) {
					for (int x = 0; x < image.getWidth(); x++) {
						final int rgb = image.getRGB(x, y);
						final int r = (rgb >> 16) & 0xFF;
						final int g = (rgb >> 8) & 0xFF;
						final int b = rgb & 0xFF;
						if (r > 120 && r > g * 2 && r > b * 2) {
							red++;
						}
						if (r < 80 && g < 80 && b < 80) {
							dark++;
						}
					}
				}
				assertEquals(0, red);
				assertTrue(dark > 0);
			}
		} finally {
			deleteRecursively(dir);
		}
	}

	private static PrintDocument compose(final Score score, final PrintSettings settings) {
		final ApplicationContext context = new ApplicationContext();
		final PrintView view = new PrintViewBuilder().build(context, score, settings.getStaffZoom());
		return PrintDocumentPaginator.paginate(view, settings, () -> false);
	}

	private static boolean hasEmbeddedFont(final PDResources resources) throws IOException {
		if (resources == null) {
			return false;
		}
		for (final COSName name : resources.getFontNames()) {
			final PDFont font = resources.getFont(name);
			if (font != null && font.isEmbedded()) {
				return true;
			}
		}
		for (final COSName name : resources.getXObjectNames()) {
			final PDXObject xObject = resources.getXObject(name);
			if (xObject instanceof final PDFormXObject form && hasEmbeddedFont(form.getResources())) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasImageXObject(final PDResources resources) throws IOException {
		if (resources == null) {
			return false;
		}
		for (final COSName name : resources.getXObjectNames()) {
			final PDXObject xObject = resources.getXObject(name);
			if (xObject instanceof PDImageXObject) {
				return true;
			}
			if (xObject instanceof final PDFormXObject form && hasImageXObject(form.getResources())) {
				return true;
			}
		}
		return false;
	}

	private static int countDark(final BufferedImage image, final int x0, final int y0, final int w,
			final int h) {
		int count = 0;
		for (int y = y0; y < Math.min(image.getHeight(), y0 + h); y++) {
			for (int x = x0; x < Math.min(image.getWidth(), x0 + w); x++) {
				final int rgb = image.getRGB(x, y);
				final int r = (rgb >> 16) & 0xFF;
				final int g = (rgb >> 8) & 0xFF;
				final int b = rgb & 0xFF;
				if (r < 160 && g < 160 && b < 160) {
					count++;
				}
			}
		}
		return count;
	}

	private static Score forcedSystemsScore(final int measures) {
		final Score score = new Score("test");
		final Staff staff = new Staff();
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

	private static void deleteRecursively(final Path dir) throws IOException {
		if (dir == null || !Files.exists(dir)) {
			return;
		}
		try (Stream<Path> paths = Files.walk(dir)) {
			paths.sorted(Comparator.reverseOrder()).forEach(path -> {
				try {
					Files.deleteIfExists(path);
				} catch (final IOException e) {
					throw new RuntimeException(e);
				}
			});
		}
	}

}
