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

public class MultiRestStartBar extends StandardBar implements Bar {

	private int barCount;
	private boolean printOnce;
	private boolean showBars;
	private boolean showRests;

	MultiRestStartBar() {
		// package only
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitMultiRestStartBar(this);
	}

	public int getBarCount() {
		return barCount;
	}

	public void setBarCount(final int barCount) {
		this.barCount = barCount;
	}

	public boolean isPrintOnce() {
		return printOnce;
	}

	public void setPrintOnce(final boolean printOnce) {
		this.printOnce = printOnce;
	}

	public boolean isShowBars() {
		return showBars;
	}

	public void setShowBars(final boolean showBars) {
		this.showBars = showBars;
	}

	public boolean isShowRests() {
		return showRests;
	}

	public void setShowRests(final boolean showRests) {
		this.showRests = showRests;
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final MultiRestStartBar bar) {
			barCount = bar.barCount;
			printOnce = bar.printOnce;
			showBars = bar.showBars;
			showRests = bar.showRests;
		}
	}

	@Override
	public void addElement(final VisibleElement element) {
		// TODO Auto-generated method stub

	}

	@Override
	public VisibleElement getElement(final int index) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public int getElementsCount() {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public void setExcludeFromBarCount(final boolean excludeFromBarCount) {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean isExcludeFromBarCount() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public void setSysBreak(final boolean sysBreak) {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean isSysBreak() {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public void setStyle(final BarStyle style) {
		// TODO Auto-generated method stub

	}

	@Override
	public BarStyle getStyle() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String toString() {
		return "MultiRestStartBar [barCount=" + barCount + ", printOnce=" + printOnce + ", showBars=" + showBars
				+ ", showRests=" + showRests + ", toString()=" + super.toString() + "]";
	}

}
