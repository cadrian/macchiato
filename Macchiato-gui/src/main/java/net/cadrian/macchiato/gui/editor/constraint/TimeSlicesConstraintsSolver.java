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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.layout.TimeSlice;

public class TimeSlicesConstraintsSolver implements ConstraintsSolver<TimeSlice> {

	private static final Logger LOGGER = LoggerFactory.getLogger(TimeSlicesConstraintsSolver.class);

	private final Map<TimeSlice, ConstraintNode<TimeSlice>> nodes = new HashMap<>();

	public TimeSlicesConstraintsSolver(final TimeSlice timeSlice, final double zoom) {
		// LOGGER.debug("Create time slices solver");

		final ConstraintNode<TimeSlice> node = addNode(timeSlice);

		int n = 0;
		// Slices are ordered by their time. It helps skip redundant relations
		final Set<TimeSlice> slices = new HashSet<>();
		for (final TimeSlice slice : timeSlice.getNext()) {
			if (!slices.contains(slice)) {
				final ConstraintNode<TimeSlice> nextNode = addNode(slice);
				final TimeSlicesConstraintMinDistance constraint = new TimeSlicesConstraintMinDistance(node, nextNode,
						zoom);
				node.addConstraint(constraint);
				n++;
				slices.add(slice);
			} else {
				LOGGER.debug("skipping redundant slice relation");
			}
		}

		LOGGER.debug("Created {} constraints", n);
	}

	private ConstraintNode<TimeSlice> addNode(final TimeSlice slice) {
		final ConstraintNode<TimeSlice> node = new ConstraintNode<>(slice);
		node.setPosition(slice.getPosition());
		nodes.put(slice, node);
		return node;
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
