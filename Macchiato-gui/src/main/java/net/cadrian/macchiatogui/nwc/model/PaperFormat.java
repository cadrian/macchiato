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
package net.cadrian.macchiatogui.nwc.model;

import java.util.Objects;

/**
 * Immutable paper format: named/custom paper dimensions in points, orientation,
 * and print resolution in dots per inch.
 */
public final class PaperFormat {

	public static final int DEFAULT_DPI = 300;
	public static final String A4_NAME = "A4";
	public static final String LETTER_NAME = "Letter";
	public static final String CUSTOM_NAME = "Custom";

	/** A4 portrait width: 210 mm. */
	public static final double A4_WIDTH_POINTS = 210.0 * 72.0 / 25.4;
	/** A4 portrait height: 297 mm. */
	public static final double A4_HEIGHT_POINTS = 297.0 * 72.0 / 25.4;
	/** US Letter portrait width: 8.5 in. */
	public static final double LETTER_WIDTH_POINTS = 8.5 * 72.0;
	/** US Letter portrait height: 11 in. */
	public static final double LETTER_HEIGHT_POINTS = 11.0 * 72.0;

	private final String name;
	private final double widthPoints;
	private final double heightPoints;
	private final PageOrientation orientation;
	private final int printDpi;

	public PaperFormat(final String name, final double widthPoints, final double heightPoints,
			final PageOrientation orientation, final int printDpi) {
		if (!Double.isFinite(widthPoints) || widthPoints <= 0) {
			throw new IllegalArgumentException("invalid paper width: " + widthPoints);
		}
		if (!Double.isFinite(heightPoints) || heightPoints <= 0) {
			throw new IllegalArgumentException("invalid paper height: " + heightPoints);
		}
		this.name = name == null || name.isBlank() ? CUSTOM_NAME : name;
		this.widthPoints = widthPoints;
		this.heightPoints = heightPoints;
		this.orientation = orientation == null ? PageOrientation.PORTRAIT : orientation;
		this.printDpi = printDpi > 0 ? printDpi : DEFAULT_DPI;
	}

	public static PaperFormat defaultFormat() {
		return new PaperFormat(A4_NAME, A4_WIDTH_POINTS, A4_HEIGHT_POINTS, PageOrientation.PORTRAIT, DEFAULT_DPI);
	}

	public static PaperFormat a4(final PageOrientation orientation, final int printDpi) {
		return new PaperFormat(A4_NAME, A4_WIDTH_POINTS, A4_HEIGHT_POINTS, orientation, printDpi);
	}

	public static PaperFormat letter(final PageOrientation orientation, final int printDpi) {
		return new PaperFormat(LETTER_NAME, LETTER_WIDTH_POINTS, LETTER_HEIGHT_POINTS, orientation, printDpi);
	}

	public static PaperFormat custom(final String name, final double widthPoints, final double heightPoints,
			final PageOrientation orientation, final int printDpi) {
		return new PaperFormat(name, widthPoints, heightPoints, orientation, printDpi);
	}

	public String getName() {
		return name;
	}

	/**
	 * Paper width in points before orientation is applied (portrait dimension).
	 */
	public double getPortraitWidthPoints() {
		return widthPoints;
	}

	/**
	 * Paper height in points before orientation is applied (portrait dimension).
	 */
	public double getPortraitHeightPoints() {
		return heightPoints;
	}

	public PageOrientation getOrientation() {
		return orientation;
	}

	public int getPrintDpi() {
		return printDpi;
	}

	/**
	 * Final page width in points after orientation is applied.
	 */
	public double getPageWidthPoints() {
		return orientation == PageOrientation.LANDSCAPE ? heightPoints : widthPoints;
	}

	/**
	 * Final page height in points after orientation is applied.
	 */
	public double getPageHeightPoints() {
		return orientation == PageOrientation.LANDSCAPE ? widthPoints : heightPoints;
	}

	public double getPageWidthInches() {
		return getPageWidthPoints() / 72.0;
	}

	public double getPageHeightInches() {
		return getPageHeightPoints() / 72.0;
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, widthPoints, heightPoints, orientation, printDpi);
	}

	@Override
	public boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof final PaperFormat other)) {
			return false;
		}
		return Objects.equals(name, other.name) && Double.compare(widthPoints, other.widthPoints) == 0
				&& Double.compare(heightPoints, other.heightPoints) == 0 && orientation == other.orientation
				&& printDpi == other.printDpi;
	}

	@Override
	public String toString() {
		return "PaperFormat [name=" + name + ", widthPoints=" + widthPoints + ", heightPoints=" + heightPoints
				+ ", orientation=" + orientation + ", printDpi=" + printDpi + "]";
	}

}
