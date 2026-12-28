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

public class Margins {

	private float left;
	private float top;
	private float right;
	private float bottom;
	private boolean mirror;

	Margins() {
		// package only
	}

	public void copyFrom(final Margins source) {
		left = source.left;
		top = source.top;
		right = source.right;
		bottom = source.bottom;
		mirror = source.mirror;
	}

	public float getLeft() {
		return left;
	}

	public void setLeft(final float left) {
		this.left = left;
	}

	public float getTop() {
		return top;
	}

	public void setTop(final float top) {
		this.top = top;
	}

	public float getRight() {
		return right;
	}

	public void setRight(final float right) {
		this.right = right;
	}

	public float getBottom() {
		return bottom;
	}

	public void setBottom(final float bottom) {
		this.bottom = bottom;
	}

	public boolean isMirror() {
		return mirror;
	}

	public void setMirror(final boolean mirror) {
		this.mirror = mirror;
	}

}
