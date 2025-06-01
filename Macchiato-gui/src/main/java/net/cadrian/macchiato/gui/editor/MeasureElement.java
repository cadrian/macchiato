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
package net.cadrian.macchiato.gui.editor;

import java.awt.Graphics2D;

public interface MeasureElement {

	double getPreferredWidth(double zoom);

	/**
	 * Draw this element.
	 * 
	 * Note: x and y are already zoomed
	 * 
	 * @param g2
	 * @param x
	 * @param y
	 * @param zoom
	 */
	void draw(Graphics2D g2, double x, double y, double zoom);

	double getGlyphWidth(double zoom);

}
