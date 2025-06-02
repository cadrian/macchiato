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

import java.util.ArrayList;
import java.util.List;

public class StandardBar extends VisibleElement implements Bar {

	private BarStyle style = BarStyle.SINGLE;
	private boolean sysBreak;
	private boolean excludeFromBarCount;
	private final List<VisibleElement> elements = new ArrayList<>();

	StandardBar() {
		// package only
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitStandardBar(this);
	}

	@Override
	public BarStyle getStyle() {
		return style;
	}

	@Override
	public void setStyle(final BarStyle style) {
		this.style = style;
	}

	@Override
	public boolean isSysBreak() {
		return sysBreak;
	}

	@Override
	public void setSysBreak(final boolean sysBreak) {
		this.sysBreak = sysBreak;
	}

	@Override
	public boolean isExcludeFromBarCount() {
		return excludeFromBarCount;
	}

	@Override
	public void setExcludeFromBarCount(final boolean excludeFromBarCount) {
		this.excludeFromBarCount = excludeFromBarCount;
	}

	@Override
	public int getElementsCount() {
		return elements.size();
	}

	@Override
	public VisibleElement getElement(final int index) {
		return elements.get(index);
	}

	@Override
	public void addElement(final VisibleElement element) {
		elements.add(element);
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final StandardBar bar) {
			style = bar.style;
			sysBreak = bar.sysBreak;
			excludeFromBarCount = bar.excludeFromBarCount;
			elements.clear();
			elements.addAll(bar.elements);
		}
	}

	@Override
	public String toString() {
		return "StandardBar [style=" + style + ", sysBreak=" + sysBreak + ", excludeFromBarCount=" + excludeFromBarCount
				+ ", elements=" + elements + "]";
	}

}
