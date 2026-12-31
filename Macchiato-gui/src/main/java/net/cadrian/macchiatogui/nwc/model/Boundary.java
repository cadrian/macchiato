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

public class Boundary extends VisibleElement {

	private BoundaryStyle style = BoundaryStyle.COLLAPSE;
	private int width;
	private boolean systemConnections;
	private boolean newPage;
	private int upper;
	private int lower;

	public Boundary() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitBoundary(this);
	}

	public BoundaryStyle getStyle() {
		return style;
	}

	public void setStyle(final BoundaryStyle style) {
		this.style = style;
	}

	public int getWidth() {
		return width;
	}

	public void setWidth(final int width) {
		this.width = width;
	}

	public boolean isSystemConnections() {
		return systemConnections;
	}

	public void setSystemConnections(final boolean systemConnections) {
		this.systemConnections = systemConnections;
	}

	public boolean isNewPage() {
		return newPage;
	}

	public void setNewPage(final boolean newPage) {
		this.newPage = newPage;
	}

	public int getUpper() {
		return upper;
	}

	public void setUpper(final int upper) {
		this.upper = upper;
	}

	public int getLower() {
		return lower;
	}

	public void setLower(final int lower) {
		this.lower = lower;
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final Boundary boundary) {
			style = boundary.style;
			width = boundary.width;
			systemConnections = boundary.systemConnections;
			newPage = boundary.newPage;
			upper = boundary.upper;
			lower = boundary.lower;
		}
	}

	@Override
	public String toString() {
		return "Boundary [style=" + style + ", width=" + width + ", systemConnections=" + systemConnections
				+ ", newPage=" + newPage + ", upper=" + upper + ", lower=" + lower + "]";
	}

}
