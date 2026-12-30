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

import java.awt.print.PageFormat;
import java.awt.print.Paper;

import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;

/**
 * Converts the deterministic print page format into an AWT PageFormat while
 * preserving the printer's hardware imageable margins when available.
 */
public final class PrintablePageFormat {

	private static final double EPSILON = 0.01;

	private PrintablePageFormat() {
		// utility class
	}

	public static PageFormat createPageFormat(final PrintSettings settings) {
		return createPageFormat(settings, null);
	}

	public static PageFormat createPageFormat(final PrintSettings settings, final PageFormat printerDefault) {
		final PaperFormat desired = settings.getPaperFormat();
		final double width = desired.getPortraitWidthPoints();
		final double height = desired.getPortraitHeightPoints();
		double marginLeft = 0.0;
		double marginTop = 0.0;
		double marginRight = 0.0;
		double marginBottom = 0.0;
		if (printerDefault != null) {
			final Paper printerPaper = printerDefault.getPaper();
			if (printerPaper != null && printerPaper.getWidth() > 0 && printerPaper.getHeight() > 0) {
				marginLeft = Math.max(0.0, printerPaper.getImageableX());
				marginTop = Math.max(0.0, printerPaper.getImageableY());
				marginRight = Math.max(0.0,
						printerPaper.getWidth() - printerPaper.getImageableX() - printerPaper.getImageableWidth());
				marginBottom = Math.max(0.0,
						printerPaper.getHeight() - printerPaper.getImageableY() - printerPaper.getImageableHeight());
			}
		}
		if (marginLeft + marginRight >= width) {
			marginLeft = 0.0;
			marginRight = 0.0;
		}
		if (marginTop + marginBottom >= height) {
			marginTop = 0.0;
			marginBottom = 0.0;
		}
		final Paper paper = new Paper();
		paper.setSize(width, height);
		paper.setImageableArea(marginLeft, marginTop, Math.max(0.0, width - marginLeft - marginRight),
				Math.max(0.0, height - marginTop - marginBottom));
		final PageFormat result = new PageFormat();
		result.setPaper(paper);
		result.setOrientation(desired.getOrientation() == PageOrientation.LANDSCAPE ? PageFormat.LANDSCAPE
				: PageFormat.PORTRAIT);
		return result;
	}

	public record PageTransform(double scale, double offsetX, double offsetY) {
	}

	/**
	 * Compute a transform from logical page pixels to printer points that maps
	 * content into the printer imageable area. Content is never scaled up; if it
	 * exceeds the imageable area it is scaled down and centered. If it fits, its
	 * existing page position is kept unless it needs shifting to stay inside.
	 */
	/** Default PDF print-safe margin (1 inch) when page-setup margins are smaller. */
	public static final double PDF_SAFE_MARGIN_POINTS = 72.0;

	/**
	 * Transform used by PDF export and print preview: like printing output, map
	 * the page content boxes into a print-safe area so small configured margins do
	 * not produce edge-to-edge PDFs. Content is never scaled up; margins already
	 * larger than the safe margin are preserved.
	 */
	public static PageTransform computePdfPageTransform(final PrintSettings settings) {
		final double width = settings.getPageWidthPoints();
		final double height = settings.getPageHeightPoints();
		final double margin = Math.min(PDF_SAFE_MARGIN_POINTS, 0.15 * Math.min(width, height));
		return computePageTransform(settings, margin, margin, width - margin, height - margin);
	}

	public static PageTransform computePageTransform(final PrintSettings settings, final PageFormat pageFormat) {
		double imageLeft = pageFormat.getImageableX();
		double imageTop = pageFormat.getImageableY();
		double imageRight = imageLeft + pageFormat.getImageableWidth();
		double imageBottom = imageTop + pageFormat.getImageableHeight();
		if (pageFormat.getWidth() - (imageRight - imageLeft) > EPSILON
				|| pageFormat.getHeight() - (imageBottom - imageTop) > EPSILON) {
			// Keep strokes/barlines away from the printer clip boundary.
			final double inset = 1.0;
			imageLeft += inset;
			imageTop += inset;
			imageRight -= inset;
			imageBottom -= inset;
		}
		return computePageTransform(settings, imageLeft, imageTop, imageRight, imageBottom);
	}

	/**
	 * Compute a transform from logical page pixels to points that maps content
	 * into the given imageable rectangle (all coordinates in points). Content is
	 * never scaled up; if it exceeds the rectangle it is scaled down and centered.
	 */
	public static PageTransform computePageTransform(final PrintSettings settings, final double imageLeft,
			final double imageTop, final double imageRight, final double imageBottom) {
		final double dpiScale = 72.0 / settings.getPrintDpi();
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		for (int pageNumber = 1; pageNumber <= 2; pageNumber++) {
			final PageBox box = settings.getContentBox(pageNumber);
			final double x0 = box.x() * dpiScale;
			final double y0 = box.y() * dpiScale;
			final double x1 = (box.x() + box.width()) * dpiScale;
			final double y1 = (box.y() + box.height()) * dpiScale;
			minX = Math.min(minX, x0);
			minY = Math.min(minY, y0);
			maxX = Math.max(maxX, x1);
			maxY = Math.max(maxY, y1);
		}
		if (!Double.isFinite(minX) || maxX <= minX || maxY <= minY) {
			return new PageTransform(1.0, 0.0, 0.0);
		}
		final double contentWidth = maxX - minX;
		final double contentHeight = maxY - minY;
		final double imageWidth = Math.max(0.0, imageRight - imageLeft);
		final double imageHeight = Math.max(0.0, imageBottom - imageTop);
		double scale = 1.0;
		if (contentWidth > imageWidth + EPSILON || contentHeight > imageHeight + EPSILON) {
			scale = Math.min(imageWidth / contentWidth, imageHeight / contentHeight);
			if (!Double.isFinite(scale) || scale <= 0.0) {
				scale = 1.0;
			}
		}
		double offsetX = 0.0;
		double offsetY = 0.0;
		if (scale < 1.0) {
			offsetX = imageLeft + (imageWidth - contentWidth * scale) / 2.0 - minX * scale;
			offsetY = imageTop + (imageHeight - contentHeight * scale) / 2.0 - minY * scale;
		} else {
			if (minX < imageLeft - EPSILON) {
				offsetX = imageLeft - minX;
			} else if (maxX > imageRight + EPSILON) {
				offsetX = imageRight - maxX;
			}
			if (minY < imageTop - EPSILON) {
				offsetY = imageTop - minY;
			} else if (maxY > imageBottom + EPSILON) {
				offsetY = imageBottom - maxY;
			}
		}
		return new PageTransform(scale, offsetX, offsetY);
	}

	/**
	 * Whether the score's page content box falls outside the printer's imageable
	 * area for the supplied page format (checks both mirror-margin sides).
	 */
	public static boolean isContentOutsideImageable(final PrintSettings settings, final PageFormat pageFormat) {
		final double left = pageFormat.getImageableX();
		final double top = pageFormat.getImageableY();
		final double right = left + pageFormat.getImageableWidth();
		final double bottom = top + pageFormat.getImageableHeight();
		final double toPoints = 72.0 / settings.getPrintDpi();
		for (int pageNumber = 1; pageNumber <= 2; pageNumber++) {
			final PageBox box = settings.getContentBox(pageNumber);
			final double x0 = box.x() * toPoints;
			final double y0 = box.y() * toPoints;
			final double x1 = (box.x() + box.width()) * toPoints;
			final double y1 = (box.y() + box.height()) * toPoints;
			if (x0 < left - EPSILON || y0 < top - EPSILON || x1 > right + EPSILON || y1 > bottom + EPSILON) {
				return true;
			}
		}
		return false;
	}

}
