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

import java.util.Collections;
import java.util.List;

/**
 * Basic interface used for correct layout
 */
public interface MusicalEvent {

	long getStartTime();

	long getDuration();

	double getPosition();

	double getPreferredWidth(boolean viewerMode, double zoom);

	void setPosition(double position);

	int getAccidentalOffset();

	void setAccidentalOffset(int offset);

	void accept(MusicalEventVisitor visitor);

	StaffEditor getStaff();

	boolean isTimeless();

	/** Whether this event participates in horizontal layout constraints. */
	default boolean isLayoutEvent() {
		return true;
	}

	default List<MusicalEvent> getElementsToDraw() {
		return Collections.singletonList(this);
	}

	/**
	 * Rightmost X of this element's drawn content (position + preferredWidth).
	 * Override for spanning glyphs like multi-bar rests.
	 */
	default double getDrawMaxX(final boolean viewerMode, final double zoom) {
		return getPosition() + getPreferredWidth(viewerMode, zoom);
	}

	/**
	 * Vertical draw extent as offsets from the element's draw origin y
	 * (negative = above origin, positive = below). The default is a conservative
	 * finite band; elements with wide vertical reach override it.
	 */
	default double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		final double pad = 4 * zoom;
		return new double[] { -pad, pad };
	}

}
