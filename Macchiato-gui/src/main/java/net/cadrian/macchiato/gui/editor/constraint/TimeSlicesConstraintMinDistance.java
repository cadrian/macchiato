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
package net.cadrian.macchiato.gui.editor.constraint;

import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.gui.editor.layout.TimeSlice;

public class TimeSlicesConstraintMinDistance implements Constraint<TimeSlice> {

	private final ConstraintNode<TimeSlice> left;
	private final ConstraintNode<TimeSlice> right;
	private final double zoom;

	TimeSlicesConstraintMinDistance(final ConstraintNode<TimeSlice> left, final ConstraintNode<TimeSlice> right,
			final double zoom) {
		this.left = left;
		this.right = right;
		this.zoom = zoom;
	}

	@Override
	public boolean solve() {
		final TimeSlice leftTimeSlice = left.getObject();
		final double leftDelta = left.getPosition() - leftTimeSlice.getPosition();
		final MusicalEvent lastEventLeft = leftTimeSlice.getEvent(leftTimeSlice.getEventsCount() - 1);
		final double lastEventLeftPosition = lastEventLeft.getPosition() + leftDelta;
		final double minPosition = Math.max(lastEventLeftPosition + lastEventLeft.getPreferredWidth(zoom),
				left.getPosition() + leftTimeSlice.getWidth()) + zoom / 10;
		if (right.getPosition() < minPosition) {
			right.setPosition(minPosition);
			return true;
		}
		return false;
	}

}
