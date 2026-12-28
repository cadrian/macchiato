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

public class TempoVariance extends VisibleElement {

	private TempoVarianceStyle style = TempoVarianceStyle.ACCELERANDO;
	private int pause;
	private TextJustify justify = TextJustify.LEFT;
	private TextPlacement placement = TextPlacement.BEST_FIT_FORWARD;

	public TempoVariance() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitTempoVariance(this);
	}

	public TempoVarianceStyle getStyle() {
		return style;
	}

	public void setStyle(final TempoVarianceStyle style) {
		this.style = style == null ? TempoVarianceStyle.ACCELERANDO : style;
	}

	public int getPause() {
		return pause;
	}

	public void setPause(final int pause) {
		this.pause = Math.max(0, pause);
	}

	public TextJustify getJustify() {
		return justify;
	}

	public void setJustify(final TextJustify justify) {
		this.justify = justify == null ? TextJustify.LEFT : justify;
	}

	public TextPlacement getPlacement() {
		return placement;
	}

	public void setPlacement(final TextPlacement placement) {
		this.placement = placement == null ? TextPlacement.BEST_FIT_FORWARD : placement;
	}

	@Override
	public String toString() {
		return "TempoVariance [style=" + style + ", pause=" + pause + ", " + super.toString() + "]";
	}

}
