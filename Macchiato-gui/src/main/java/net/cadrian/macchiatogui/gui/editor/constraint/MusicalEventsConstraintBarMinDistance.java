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

/**
 * Minimum distance between two consecutive bar-lines at the same time slice
 * (e.g. a regular bar immediately followed by the staff's ending bar). The
 * generic {@link MusicalEventsConstraintMinDistance} sizes its gap mostly off
 * the left element's own width, which is fine for notes/rests but reads as
 * cramped for two thin bar-line glyphs — this uses a fixed, more generous gap
 * of one zoom unit (roughly one staff space) instead, which is a reasonable
 * starting point rather than a value tuned for pixel-exact NWC parity.
 */
class MusicalEventsConstraintBarMinDistance implements Constraint<MusicalEvent> {
	private final ConstraintNode<MusicalEvent> left;
	private final ConstraintNode<MusicalEvent> right;
	private final boolean viewerMode;
	private final double minDistance;

	MusicalEventsConstraintBarMinDistance(final ConstraintNode<MusicalEvent> left,
			final ConstraintNode<MusicalEvent> right, final boolean viewerMode, final double zoom) {
		this.left = left;
		this.right = right;
		this.viewerMode = viewerMode;
		minDistance = left.getObject().getPreferredWidth(viewerMode, zoom) + zoom;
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
		return "ConstraintBarMinDistance [left=" + left.getObject() + ", right=" + right.getObject() + ", viewerMode="
				+ viewerMode + ", minDistance=" + minDistance + "]";
	}

}
