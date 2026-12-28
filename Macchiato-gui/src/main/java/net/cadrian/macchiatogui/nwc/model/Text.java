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

public class Text extends VisibleElement {

	private String text = "";
	private String font = FontStyle.STAFF_ITALIC.getKey();
	private float scale = 100f;
	private TextJustify justify = TextJustify.LEFT;
	private TextPlacement placement = TextPlacement.BEST_FIT_FORWARD;

	public Text() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitText(this);
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text == null ? "" : text;
	}

	public String getFont() {
		return font;
	}

	public void setFont(final String font) {
		this.font = font == null || font.isBlank() ? FontStyle.STAFF_ITALIC.getKey() : font;
	}

	public float getScale() {
		return scale;
	}

	public void setScale(final float scale) {
		this.scale = scale <= 0 ? 100f : scale;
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
		return "Text [text=" + text + ", font=" + font + ", scale=" + scale + ", justify=" + justify + ", placement="
				+ placement + ", " + super.toString() + "]";
	}

}
