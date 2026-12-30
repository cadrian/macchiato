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

public class PageSetup {

	public static final String DEFAULT_NOTATION_TYPEFACE = "Bravura";

	private float staffSize;
	private int zoom;
	private boolean titlePage;
	private boolean justifyVertically;
	private boolean printSystemSeparatorMark;
	private boolean extendLastSystem;
	private boolean durationPadding = true;
	private int pageNumbers;
	private StaffLabels staffLabels = StaffLabels.NONE;
	private BarNumbers barNumbers = BarNumbers.NONE;
	private int startingBar = 1;
	private final Margins margins = new Margins();
	private final Fonts fonts = new Fonts();
	private boolean allowLayering = true;
	private String notationTypeface = DEFAULT_NOTATION_TYPEFACE;
	private MarginUnits marginUnits = MarginUnits.CENTIMETERS;
	private boolean proportionallyScaleStaffFonts = true;
	private PageFormatMode pageFormatMode = PageFormatMode.EXPLICIT;
	private PaperFormat paperFormat = PaperFormat.defaultFormat();

	PageSetup() {
		// package only
	}

	public void copyFrom(final PageSetup source) {
		staffSize = source.staffSize;
		zoom = source.zoom;
		titlePage = source.titlePage;
		justifyVertically = source.justifyVertically;
		printSystemSeparatorMark = source.printSystemSeparatorMark;
		extendLastSystem = source.extendLastSystem;
		durationPadding = source.durationPadding;
		pageNumbers = source.pageNumbers;
		staffLabels = source.staffLabels;
		barNumbers = source.barNumbers;
		startingBar = source.startingBar;
		allowLayering = source.allowLayering;
		notationTypeface = source.notationTypeface;
		marginUnits = source.marginUnits;
		proportionallyScaleStaffFonts = source.proportionallyScaleStaffFonts;
		pageFormatMode = source.pageFormatMode;
		paperFormat = source.paperFormat;
		margins.copyFrom(source.margins);
		fonts.copyFrom(source.fonts);
	}

	public float getStaffSize() {
		return staffSize;
	}

	public void setStaffSize(final float staffSize) {
		this.staffSize = staffSize;
	}

	public int getZoom() {
		return zoom;
	}

	public void setZoom(final int zoom) {
		this.zoom = zoom;
	}

	public boolean isTitlePage() {
		return titlePage;
	}

	public void setTitlePage(final boolean titlePage) {
		this.titlePage = titlePage;
	}

	public boolean isJustifyVertically() {
		return justifyVertically;
	}

	public void setJustifyVertically(final boolean justifyVertically) {
		this.justifyVertically = justifyVertically;
	}

	public boolean isPrintSystemSeparatorMark() {
		return printSystemSeparatorMark;
	}

	public void setPrintSystemSeparatorMark(final boolean printSystemSeparatorMark) {
		this.printSystemSeparatorMark = printSystemSeparatorMark;
	}

	public boolean isExtendLastSystem() {
		return extendLastSystem;
	}

	public void setExtendLastSystem(final boolean extendLastSystem) {
		this.extendLastSystem = extendLastSystem;
	}

	public boolean isDurationPadding() {
		return durationPadding;
	}

	public void setDurationPadding(final boolean durationPadding) {
		this.durationPadding = durationPadding;
	}

	public int getPageNumbers() {
		return pageNumbers;
	}

	public void setPageNumbers(final int pageNumbers) {
		this.pageNumbers = pageNumbers;
	}

	public StaffLabels getStaffLabels() {
		return staffLabels;
	}

	public void setStaffLabels(final StaffLabels staffLabels) {
		this.staffLabels = staffLabels;
	}

	public BarNumbers getBarNumbers() {
		return barNumbers;
	}

	public void setBarNumbers(final BarNumbers barNumbers) {
		this.barNumbers = barNumbers;
	}

	public int getStartingBar() {
		return startingBar;
	}

	public void setStartingBar(final int startingBar) {
		this.startingBar = startingBar;
	}

	public Margins getMargins() {
		return margins;
	}

	public Fonts getFonts() {
		return fonts;
	}

	public PageSetup copy() {
		final PageSetup result = new PageSetup();
		result.copyFrom(this);
		return result;
	}

	public boolean isAllowLayering() {
		return allowLayering;
	}

	public void setAllowLayering(final boolean allowLayering) {
		this.allowLayering = allowLayering;
	}

	public String getNotationTypeface() {
		return notationTypeface;
	}

	public void setNotationTypeface(final String notationTypeface) {
		this.notationTypeface = notationTypeface == null || notationTypeface.isBlank() ? DEFAULT_NOTATION_TYPEFACE
				: notationTypeface;
	}

	public MarginUnits getMarginUnits() {
		return marginUnits;
	}

	public void setMarginUnits(final MarginUnits marginUnits) {
		this.marginUnits = marginUnits == null ? MarginUnits.CENTIMETERS : marginUnits;
	}

	public boolean isProportionallyScaleStaffFonts() {
		return proportionallyScaleStaffFonts;
	}

	public void setProportionallyScaleStaffFonts(final boolean proportionallyScaleStaffFonts) {
		this.proportionallyScaleStaffFonts = proportionallyScaleStaffFonts;
	}

	public PageFormatMode getPageFormatMode() {
		return pageFormatMode;
	}

	public void setPageFormatMode(final PageFormatMode pageFormatMode) {
		this.pageFormatMode = pageFormatMode == null ? PageFormatMode.EXPLICIT : pageFormatMode;
	}

	public PaperFormat getPaperFormat() {
		return paperFormat;
	}

	public void setPaperFormat(final PaperFormat paperFormat) {
		this.paperFormat = paperFormat == null ? PaperFormat.defaultFormat() : paperFormat;
	}
}
