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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.layout.TimeSlice;

public class TimeSlicesConstraintsSolver implements ConstraintsSolver<TimeSlice> {

	private static final Logger LOGGER = LoggerFactory.getLogger(TimeSlicesConstraintsSolver.class);

	private final Map<TimeSlice, ConstraintNode<TimeSlice>> nodes = new HashMap<>();

	public TimeSlicesConstraintsSolver(final List<TimeSlice> timeSlices, final double zoom) {
		//LOGGER.debug("Create time slices solver");

		final int nt = timeSlices.size();
		for (int t = 0; t < nt; t++) {
			final TimeSlice slice = timeSlices.get(t);
			final ConstraintNode<TimeSlice> node = new ConstraintNode<>(slice);
			node.setPosition(slice.getPosition());
			nodes.put(slice, node);
		}

		int n = 0;
		for (int t1 = 0; t1 < nt - 1; t1++) {
			final TimeSlice slice1 = timeSlices.get(t1);
			final ConstraintNode<TimeSlice> node1 = nodes.get(slice1);
			final Set<TimeSlice> next1 = slice1.getNext();
			for (int t2 = t1 + 1; t2 < nt; t2++) {
				final TimeSlice slice2 = timeSlices.get(t2);
				if (next1.contains(slice2)) {
					final ConstraintNode<TimeSlice> node2 = nodes.get(slice2);
					node1.addConstraint(new TimeSlicesConstraintMinDistance(node1, node2, zoom));
					n++;
				}
			}
		}

		//LOGGER.debug("Created {} constraints", n);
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
				node.getObject().setPosition((int) (node.getPosition() + .5));
			}
		}
		return result;
	}

}
