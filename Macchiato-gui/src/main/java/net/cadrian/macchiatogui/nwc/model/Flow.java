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

public class Flow extends VisibleElement {

	private FlowStyle style = FlowStyle.SEGNO;
	private TextJustify justify = TextJustify.LEFT;

	public Flow() {
		setVisibility(Visibility.TOP_STAFF);
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitFlow(this);
	}

	public FlowStyle getStyle() {
		return style;
	}

	public void setStyle(final FlowStyle style) {
		this.style = style;
	}

	public TextJustify getJustify() {
		return justify;
	}

	public void setJustify(final TextJustify justify) {
		this.justify = justify == null ? TextJustify.LEFT : justify;
	}

	public float getPosition() {
		return getPosition(0);
	}

	public void setPosition(final float position) {
		setPosition(0, position);
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final Flow flow) {
			style = flow.style;
			justify = flow.justify;
		}
	}

	@Override
	public String toString() {
		return "Flow [style=" + style + ", justify=" + justify + ", pos=" + getPosition() + "]";
	}

}
