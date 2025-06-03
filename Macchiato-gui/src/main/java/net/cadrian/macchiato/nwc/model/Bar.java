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
package net.cadrian.macchiato.nwc.model;

public class Bar extends VisibleElement {

	private BarStyle style = BarStyle.SINGLE;
	private boolean sysBreak;
	private boolean excludeFromBarCount;

	public Bar() {
		// package only
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitBar(this);
	}

	public BarStyle getStyle() {
		return style;
	}

	public void setStyle(final BarStyle style) {
		this.style = style;
	}

	public boolean isSysBreak() {
		return sysBreak;
	}

	public void setSysBreak(final boolean sysBreak) {
		this.sysBreak = sysBreak;
	}

	public boolean isExcludeFromBarCount() {
		return excludeFromBarCount;
	}

	public void setExcludeFromBarCount(final boolean excludeFromBarCount) {
		this.excludeFromBarCount = excludeFromBarCount;
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final Bar bar) {
			style = bar.style;
			sysBreak = bar.sysBreak;
			excludeFromBarCount = bar.excludeFromBarCount;
		}
	}

	@Override
	public String toString() {
		return "StandardBar [style=" + style + ", sysBreak=" + sysBreak + ", excludeFromBarCount=" + excludeFromBarCount
				+ "]";
	}

}
