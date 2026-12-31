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
package net.cadrian.macchiatogui.gui.editor;

/**
 * Page-level geometry/counters made available during print/PDF drawing so
 * elements may draw outside the staff/system band (page text, large custom
 * objects, etc.).
 */
public record PageRenderContext(double pageWidth, double pageHeight, double contentLeft, double contentTop,
		double contentRight, double contentBottom, int pageNumber, int systemNumber, boolean mirrorMargins) {
}
