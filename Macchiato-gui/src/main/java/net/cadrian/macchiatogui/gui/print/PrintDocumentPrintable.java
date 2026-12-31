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

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.util.function.BooleanSupplier;

/**
 * Java printing adapter for an immutable print document snapshot.
 */
public final class PrintDocumentPrintable implements Printable {

	private final PrintDocument document;
	private final PrintSettings settings;
	private final BooleanSupplier cancelled;

	public PrintDocumentPrintable(final PrintDocument document, final PrintSettings settings) {
		this(document, settings, () -> false);
	}

	public PrintDocumentPrintable(final PrintDocument document, final PrintSettings settings,
			final BooleanSupplier cancelled) {
		this.document = document;
		this.settings = settings;
		this.cancelled = cancelled == null ? () -> false : cancelled;
	}

	@Override
	public synchronized int print(final Graphics graphics, final PageFormat pageFormat, final int pageIndex)
			throws PrinterException {
		if (cancelled.getAsBoolean()) {
			throw new PrinterException("Print job cancelled");
		}
		if (document == null || pageIndex < 0 || pageIndex >= document.getPageCount()) {
			return NO_SUCH_PAGE;
		}
		final PrintPage page = document.getPages().get(pageIndex);
		final Graphics2D g2 = (Graphics2D) graphics.create();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, (int) Math.ceil(pageFormat.getWidth()),
					(int) Math.ceil(pageFormat.getHeight()));
			final PrintablePageFormat.PageTransform transform = PrintablePageFormat.computePageTransform(settings,
					pageFormat);
			final double dpiScale = 72.0 / settings.getPrintDpi();
			g2.translate(transform.offsetX(), transform.offsetY());
			g2.scale(transform.scale() * dpiScale, transform.scale() * dpiScale);
			PageRenderer.paintPage(g2, page, settings);
		} finally {
			g2.dispose();
		}
		return PAGE_EXISTS;
	}

}
