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
package net.cadrian.macchiatogui.gui.menu;

public interface ViewActions extends Actions {

	void showLabelPanel(boolean selected);

	void showBarNumberPanel(boolean selected);

	void setLayeringInEditMode(boolean selected);

	void setViewerMode(boolean selected);

	void zoomIn();

	void zoomOut();

	void resetZoom();

	void showStatusBar(boolean selected);

}
