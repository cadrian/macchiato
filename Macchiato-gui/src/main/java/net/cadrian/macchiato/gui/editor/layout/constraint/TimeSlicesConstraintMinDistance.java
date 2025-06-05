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
package net.cadrian.macchiato.gui.editor.layout.constraint;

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
		final double leftDelta = left.getPosition() - left.getObject().getPosition();
		final double rightDelta = right.getPosition() - right.getObject().getPosition();
		final MusicalEvent lastEventLeft = left.getObject().getEvent(left.getObject().getEventsCount() - 1);
		final MusicalEvent firstEventRight = right.getObject().getEvent(0);
		final double minPosition = lastEventLeft.getPosition() + leftDelta + lastEventLeft.getPreferredWidth(zoom);
		if (firstEventRight.getPosition() + rightDelta < minPosition) {
			right.setPosition(right.getPosition() + minPosition - rightDelta);
			return true;
		}
		return false;
	}

}
