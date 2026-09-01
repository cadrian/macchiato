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
package net.cadrian.macchiatogui.gui.editor.constraint;

import net.cadrian.macchiatogui.gui.editor.MusicalEvent;

class MusicalEventsConstraintMinDistance implements Constraint<MusicalEvent> {
	private final ConstraintNode<MusicalEvent> left;
	private final ConstraintNode<MusicalEvent> right;
	private final boolean viewerMode;
	private final double minDistance;

	MusicalEventsConstraintMinDistance(final ConstraintNode<MusicalEvent> left,
			final ConstraintNode<MusicalEvent> right, final boolean viewerMode, final double zoom) {
		this.left = left;
		this.right = right;
		this.viewerMode = viewerMode;
		final boolean leftIsTimeless = left.getObject().isTimeless();
		final boolean rightIsTimeless = right.getObject().isTimeless();
		minDistance = left.getObject().getPreferredWidth(viewerMode, zoom)
				+ zoom / (leftIsTimeless == rightIsTimeless ? 10 : 2);
	}

	@Override
	public boolean solve() {
		final double required = left.getPosition() + minDistance;
		if (right.getPosition() < required) {
			right.setPosition(required);
			return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return "ConstraintMinDistance [left=" + left.getObject() + ", right=" + right.getObject() + ", viewerMode="
				+ viewerMode + ", minDistance=" + minDistance + "]";
	}

}
