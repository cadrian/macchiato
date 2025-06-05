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

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalEvent;

public class ConstraintNode {

	private static final Logger LOGGER = LoggerFactory.getLogger(ConstraintNode.class);

	private final MusicalEvent event;
	private double position;
	private final List<Constraint> constraints = new ArrayList<>();

	ConstraintNode(final MusicalEvent event) {
		this.event = event;
	}

	MusicalEvent getEvent() {
		return event;
	}

	double getPosition() {
		return position;
	}

	void setPosition(final double position) {
		LOGGER.debug("x={} event: {}", position, event);
		this.position = position;
	}

	void addConstraint(final Constraint constraint) {
		constraints.add(constraint);
	}

	int getConstraintsCount() {
		return constraints.size();
	}

	Constraint getConstraint(final int index) {
		return constraints.get(index);
	}

	public boolean solve() {
		boolean result = false;
		for (final Constraint constraint : constraints) {
			final boolean changed = constraint.solve();
			result = changed || result;
		}
		return result;
	}

	@Override
	public String toString() {
		return "ConstraintNode [event=" + event + ", position=" + position + ", constraints=" + constraints + "]";
	}

}
