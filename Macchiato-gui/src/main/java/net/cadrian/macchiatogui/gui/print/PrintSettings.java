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

import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiatogui.nwc.model.Margins;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Immutable print snapshot parameters and deterministic page geometry.
 */
public final class PrintSettings {

	private static final float DEFAULT_STAFF_SIZE_POINTS = 26.25f;
	private static final double CENTIMETERS_PER_INCH = 2.54;

	private final PageSetup pageSetup;
	private final PaperFormat paperFormat;
	private final List<Integer> visibleStaffIndices;
	private final double printScale;

	public PrintSettings(final PageSetup pageSetup, final PaperFormat paperFormat,
			final List<Integer> visibleStaffIndices, final double printScale) {
		if (pageSetup == null) {
			throw new IllegalArgumentException("pageSetup is required");
		}
		this.pageSetup = pageSetup.copy();
		this.paperFormat = paperFormat == null ? PaperFormat.defaultFormat() : paperFormat;
		this.visibleStaffIndices = visibleStaffIndices == null ? List.of() : List.copyOf(visibleStaffIndices);
		this.printScale = Double.isFinite(printScale) && printScale > 0 ? printScale : 1.0;
	}

	public static PrintSettings forScore(final Score score, final PaperFormat paperFormat, final double printScale) {
		final List<Integer> visibleStaffIndices = new ArrayList<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			final Staff staff = score.getStaff(i);
			if (staff.getProperties().isVisible()) {
				visibleStaffIndices.add(i);
			}
		}
		return new PrintSettings(score.getProperties().getPageSetup(), paperFormat, visibleStaffIndices,
				printScale);
	}

	public PageSetup getPageSetup() {
		return pageSetup;
	}

	public PaperFormat getPaperFormat() {
		return paperFormat;
	}

	public List<Integer> getVisibleStaffIndices() {
		return visibleStaffIndices;
	}

	public double getPrintScale() {
		return printScale;
	}

	public int getPrintDpi() {
		return paperFormat.getPrintDpi();
	}

	public double getPageWidthPixels() {
		return paperFormat.getPageWidthInches() * getPrintDpi();
	}

	public double getPageHeightPixels() {
		return paperFormat.getPageHeightInches() * getPrintDpi();
	}

	public double getPageWidthPoints() {
		return paperFormat.getPageWidthPoints();
	}

	public double getPageHeightPoints() {
		return paperFormat.getPageHeightPoints();
	}

	/**
	 * Notation zoom in page pixels. Printer/PDF output maps page pixels to points
	 * by {@code 72 / printDpi}.
	 */
	public double getStaffZoom() {
		final float staffSize = pageSetup.getStaffSize() > 0 ? pageSetup.getStaffSize() : DEFAULT_STAFF_SIZE_POINTS;
		return staffSize * getPrintDpi() / 72.0 * printScale;
	}

	public double getMarginTopPixels() {
		return centimetersToPixels(pageSetup.getMargins().getTop());
	}

	public double getMarginBottomPixels() {
		return centimetersToPixels(pageSetup.getMargins().getBottom());
	}

	/**
	 * Left margin for a 1-based physical page number. With mirrored margins, odd
	 * (recto) pages use the inside edge on the left and outside on the right;
	 * even (verso) pages swap them.
	 */
	public double getMarginLeftPixels(final int pageNumber) {
		final Margins margins = pageSetup.getMargins();
		if (!margins.isMirror()) {
			return centimetersToPixels(margins.getLeft());
		}
		return isRecto(pageNumber) ? centimetersToPixels(margins.getLeft())
				: centimetersToPixels(margins.getRight());
	}

	/**
	 * Right margin for a 1-based physical page number, mirroring the inside/outside
	 * edges the same way as {@link #getMarginLeftPixels(int)}.
	 */
	public double getMarginRightPixels(final int pageNumber) {
		final Margins margins = pageSetup.getMargins();
		if (!margins.isMirror()) {
			return centimetersToPixels(margins.getRight());
		}
		return isRecto(pageNumber) ? centimetersToPixels(margins.getRight())
				: centimetersToPixels(margins.getLeft());
	}

	/**
	 * Content box for a 1-based physical page number, in page pixels. Negative
	 * dimensions from oversized margins are clamped to zero.
	 */
	public PageBox getContentBox(final int pageNumber) {
		final double left = getMarginLeftPixels(pageNumber);
		final double right = getMarginRightPixels(pageNumber);
		final double top = getMarginTopPixels();
		final double bottom = getMarginBottomPixels();
		final double width = Math.max(0.0, getPageWidthPixels() - left - right);
		final double height = Math.max(0.0, getPageHeightPixels() - top - bottom);
		return new PageBox(left, top, width, height);
	}

	private static boolean isRecto(final int pageNumber) {
		return Math.max(1, pageNumber) % 2 == 1;
	}

	private double centimetersToPixels(final float centimeters) {
		return centimeters / CENTIMETERS_PER_INCH * getPrintDpi();
	}

}
