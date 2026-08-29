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

	private float staffSize;
	private int zoom;
	private boolean titlePage;
	private boolean justifyVertically;
	private boolean printSystemSeparatorMark;
	private boolean extendLastSystem;
	private boolean durationPadding;
	private int pageNumbers;
	private StaffLabels staffLabels = StaffLabels.NONE;
	private BarNumbers barNumbers = BarNumbers.NONE;
	private int startingBar;
	private final Margins margins = new Margins();
	private final Fonts fonts = new Fonts();

	PageSetup() {
		// package only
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
}
