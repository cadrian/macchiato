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

public class DynamicVariance extends VisibleElement {

	private DynamicVarianceStyle style = DynamicVarianceStyle.CRESCENDO;

	public DynamicVariance() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitDynamicVariance(this);
	}

	public DynamicVarianceStyle getStyle() {
		return style;
	}

	public void setStyle(final DynamicVarianceStyle style) {
		this.style = style;
	}

	@Override
	public String toString() {
		return "DynamicVariance [style=" + style + ", toString()=" + super.toString() + "]";
	}

}
