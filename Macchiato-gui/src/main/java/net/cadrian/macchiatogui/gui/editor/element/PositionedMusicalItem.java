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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiatogui.nwc.model.StemDirection;

/**
 * Positions are relative to its PositionedMusicalElement
 */
public interface PositionedMusicalItem {

	void accept(PositionedMusicalItemVisitor visitor);

	void draw(Graphics2D g2, double x, double y, double zoom);

	long getDuration();

	double getPositionX();

	double getPositionY();

	double getWidth(double zoom);

	double getStemPositionX(double zoom);

	double getNotePositionX(double zoom);

	StemDirection getStemDirection();

	boolean hasStem();

}
