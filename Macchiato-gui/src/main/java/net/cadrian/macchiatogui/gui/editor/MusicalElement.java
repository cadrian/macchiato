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

import java.awt.Graphics2D;

import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Extends MusicalEvent to add drawing features (not used by the layout
 * subsystem)
 */
public interface MusicalElement extends MusicalEvent {

	/**
	 * Draw this element.
	 *
	 * Note: x, y and remainigWidth are already zoomed
	 */
	void draw(Graphics2D g2, double x, double y, boolean viewerMode, double zoom, final ScoreDrawContext sdc);

	void setStaff(StaffEditor staff);

	/**
	 * The model element backing this view element, or {@code null} for synthetic
	 * view-only elements.
	 */
	default VisibleElement getModelElement() {
		return null;
	}

	boolean isVisible();

	/**
	 * Whether this element should paint in the given mode. In editor mode all
	 * elements are paintable (hidden/conditional ones get hidden styling); in
	 * viewer/print mode non-print-visible elements are omitted.
	 */
	default boolean isVisible(final boolean viewerMode) {
		return isVisible();
	}

	boolean playAt(long time);

	void stopPlaying();

	void setStartTime(long startTime);

	double getWidth();

	/**
	 * Right edge used to draw the selection band. Defaults to the full drawn
	 * extent; elements whose drawn content spans more than their selectable
	 * anchor (e.g. a special ending bracket) override this to keep selection
	 * honors to the anchor while still reporting the full extent for painting.
	 */
	default double getSelectionMaxX(final boolean viewerMode, final double zoom) {
		return getDrawMaxX(viewerMode, zoom);
	}

	boolean isSelected();
}
