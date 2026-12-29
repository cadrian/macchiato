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

import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

/**
 * Shared presentation metadata for a view element: color, visibility, and
 * whether the element preserves its width in the layout.
 */
public record ElementStyle(String color, Visibility visibility, boolean wide) {

	public static final ElementStyle DEFAULT = new ElementStyle(null, null, false);

	public static ElementStyle of(final VisibleElement element) {
		if (element == null) {
			return DEFAULT;
		}
		return new ElementStyle(element.getColor(), element.getVisibility(), element.isWide());
	}

}
