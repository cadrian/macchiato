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

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;

import de.rototor.pdfbox.graphics2d.PdfBoxGraphics2D;
import de.rototor.pdfbox.graphics2d.PdfBoxGraphics2DFontTextDrawer;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

/**
 * Exports a composed print document to a vector PDF using the Java2D renderer
 * and the Debian-packaged PDFBox 2 / PDFBox-Graphics2D stack.
 */
public final class PdfExporter {

	private PdfExporter() {
		// utility class
	}

	/**
	 * Writes the document to {@code target} via a temporary sibling file and an
	 * atomic move (falling back to a plain replace if atomic move is unsupported).
	 */
	public static void export(final PrintDocument document, final PrintSettings settings, final SongInfo songInfo,
			final Path target) throws IOException {
		if (document == null) {
			throw new IOException("No printable document");
		}
		if (settings == null) {
			throw new IOException("No print settings");
		}
		if (target == null) {
			throw new IOException("No PDF target");
		}
		final Path absoluteTarget = target.toAbsolutePath();
		final Path parent = absoluteTarget.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		final Path tempDir = parent != null ? parent : Path.of(".");
		final Path temp = Files.createTempFile(tempDir, ".macchiato-pdf-", ".tmp");
		try {
			writePdf(document, settings, songInfo, temp);
			try {
				Files.move(temp, absoluteTarget, StandardCopyOption.REPLACE_EXISTING,
						StandardCopyOption.ATOMIC_MOVE);
			} catch (final AtomicMoveNotSupportedException e) {
				Files.move(temp, absoluteTarget, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			Files.deleteIfExists(temp);
		}
	}

	private static void writePdf(final PrintDocument document, final PrintSettings settings, final SongInfo songInfo,
			final Path temp) throws IOException {
		final float pageWidth = (float) settings.getPageWidthPoints();
		final float pageHeight = (float) settings.getPageHeightPoints();
		final double dpiScale = 72.0 / settings.getPrintDpi();
		final PrintablePageFormat.PageTransform pageTransform = PrintablePageFormat.computePdfPageTransform(settings);
		try (PDDocument pdf = new PDDocument()) {
			applyMetadata(pdf, songInfo);
			for (final PrintPage page : document.getPages()) {
				final PDPage pdfPage = new PDPage(new PDRectangle(pageWidth, pageHeight));
				pdf.addPage(pdfPage);
				final PdfBoxGraphics2D graphics = new PdfBoxGraphics2D(pdf, pageWidth, pageHeight);
				final EmbeddingFontDrawer fontDrawer = new EmbeddingFontDrawer();
				try {
					graphics.setFontTextDrawer(fontDrawer);
					graphics.translate(pageTransform.offsetX(), pageTransform.offsetY());
					graphics.scale(dpiScale * pageTransform.scale(), dpiScale * pageTransform.scale());
					PageRenderer.paintPage(graphics, page, settings);
				} finally {
					graphics.dispose();
					fontDrawer.close();
				}
				final PDFormXObject form = graphics.getXFormObject();
				try (PDPageContentStream content = new PDPageContentStream(pdf, pdfPage)) {
					content.drawForm(form);
				}
			}
			pdf.save(temp.toFile());
		}
	}

	private static void applyMetadata(final PDDocument pdf, final SongInfo songInfo) {
		final PDDocumentInformation info = pdf.getDocumentInformation();
		info.setCreator("Macchiato-gui");
		info.setProducer("Apache PDFBox");
		if (songInfo != null) {
			if (notBlank(songInfo.getTitle())) {
				info.setTitle(songInfo.getTitle());
			}
			if (notBlank(songInfo.getAuthor())) {
				info.setAuthor(songInfo.getAuthor());
			}
			if (notBlank(songInfo.getLyricist())) {
				info.setSubject(songInfo.getLyricist());
			}
			if (notBlank(songInfo.getCopyright1()) || notBlank(songInfo.getCopyright2())) {
				final String copyright = ((songInfo.getCopyright1() == null ? "" : songInfo.getCopyright1()) + " "
						+ (songInfo.getCopyright2() == null ? "" : songInfo.getCopyright2())).trim();
				info.setKeywords(copyright);
			}
		}
	}

	private static boolean notBlank(final String value) {
		return value != null && !value.isBlank();
	}

	/**
	 * Maps bundled TrueType fonts to embedded PDF Type0 subsets. OTF/CFF fonts
	 * (Bravura, Linux Libertine O) and synthetic styles are returned as
	 * {@code null} so PDFBoxGraphics2D emits their glyphs as vector outlines.
	 */
	private static final class EmbeddingFontDrawer extends PdfBoxGraphics2DFontTextDrawer {

		private static final String EB_GARAMOND_REGULAR = "/fonts/text/ebgaramond/EBGaramond12-Regular.ttf";
		private static final String EB_GARAMOND_BOLD = "/fonts/text/ebgaramond/EBGaramond12-Bold.ttf";
		private static final String EB_GARAMOND_ITALIC = "/fonts/text/ebgaramond/EBGaramond12-Italic.ttf";

		private final Map<String, PDFont> cache = new HashMap<>();

		@Override
		protected PDFont mapFont(final Font font, final IFontTextDrawerEnv env)
				throws IOException, FontFormatException {
			if (font == null) {
				return null;
			}
			final String family = font.getFamily();
			if (family == null || !family.startsWith("EB Garamond")) {
				return null;
			}
			final int style = font.getStyle() & (Font.BOLD | Font.ITALIC);
			final String resource;
			if (style == 0) {
				resource = EB_GARAMOND_REGULAR;
			} else if (style == Font.BOLD) {
				resource = EB_GARAMOND_BOLD;
			} else if (style == Font.ITALIC) {
				resource = EB_GARAMOND_ITALIC;
			} else {
				return null;
			}
			PDFont cached = cache.get(resource);
			if (cached == null) {
				try (InputStream stream = PdfExporter.class.getResourceAsStream(resource)) {
					if (stream == null) {
						return null;
					}
					cached = PDType0Font.load(env.getDocument(), stream, true);
					cache.put(resource, cached);
				}
			}
			return cached;
		}
	}

}
