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

import java.util.HashMap;
import java.util.Map;

import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;

public class TimeSlicesConstraintsSolver implements ConstraintsSolver<TimeSlice> {

	private final Map<TimeSlice, ConstraintNode<TimeSlice>> nodes = new HashMap<>();

	public TimeSlicesConstraintsSolver(final TimeSlice timeSlice, final boolean viewerMode, final double zoom) {
		final ConstraintNode<TimeSlice> node = addNode(timeSlice);

		for (final TimeSlice slice : timeSlice.getNext()) {
			final ConstraintNode<TimeSlice> nextNode = addNode(slice);
			final TimeSlicesConstraintLayout constraint = new TimeSlicesConstraintLayout(node, nextNode, viewerMode,
					zoom);
			node.addConstraint(constraint);
		}
	}

	private ConstraintNode<TimeSlice> addNode(final TimeSlice slice) {
		final ConstraintNode<TimeSlice> node = new ConstraintNode<>(slice);
		node.setPosition(slice.getPosition());
		nodes.put(slice, node);
		return node;
	}

	/**
	 * Sync node positions from the current slice positions before another
	 * relaxation pass.
	 */
	public void reset() {
		for (final ConstraintNode<TimeSlice> node : nodes.values()) {
			node.setPosition(node.getObject().getPosition());
		}
	}

	@Override
	public boolean solve() {
		boolean result = false;
		for (final ConstraintNode<TimeSlice> node : nodes.values()) {
			final boolean changed = node.solve();
			result |= changed;
		}
		if (result) {
			for (final ConstraintNode<TimeSlice> node : nodes.values()) {
				node.getObject().setPosition(node.getPosition());
			}
		}
		return result;
	}

}
