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
 * Keeps a group of same-type events (e.g. every staff's bar-line at a given
 * time slice, on a grand staff) aligned to a common position, via a single
 * shared "group maximum" holder rather than pairwise comparisons between every
 * member.
 *
 * This converges in a small, constant number of passes regardless of how many
 * members are in the group (worst case 2: one pass to discover the true maximum
 * wherever it happens to land in iteration order, one more to broadcast it to
 * any member visited before that point) — replacing the previous pairwise
 * {@code MusicalEventsConstraintSamePosition}, whose convergence time grew with
 * the number of staves and could exceed the layout engine's iteration cap on
 * scores with many staves (see design.md, sol-score.nwctxt investigation). It
 * also cuts the number of constraint objects for a group of n members from
 * O(n^2) pairs down to O(n).
 */
class MusicalEventsConstraintGroupPosition implements Constraint<MusicalEvent> {
	private final ConstraintNode<MusicalEvent> node;
	private final boolean viewerMode;
	private final double[] groupMax;

	MusicalEventsConstraintGroupPosition(final ConstraintNode<MusicalEvent> node, final boolean viewerMode,
			final double[] groupMax) {
		this.node = node;
		this.viewerMode = viewerMode;
		this.groupMax = groupMax;
	}

	@Override
	public boolean solve() {
		final double position = node.getPosition();
		if (position > groupMax[0]) {
			groupMax[0] = position;
			return false;
		}
		if (position < groupMax[0]) {
			node.setPosition(groupMax[0]);
			return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return "ConstraintGroupPosition [node=" + node.getObject() + ", viewerMode=" + viewerMode + ", groupMax="
				+ groupMax[0] + "]";
	}

}
