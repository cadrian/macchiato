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
