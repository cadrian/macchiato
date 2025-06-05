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

class ConstraintNode<T> {

	private static final Logger LOGGER = LoggerFactory.getLogger(ConstraintNode.class);

	private final T object;
	private double position;
	private final List<Constraint<T>> constraints = new ArrayList<>();

	ConstraintNode(final T object) {
		this.object = object;
	}

	T getObject() {
		return object;
	}

	double getPosition() {
		return position;
	}

	void setPosition(final double position) {
		LOGGER.debug("x={} event: {}", position, object);
		this.position = position;
	}

	void addConstraint(final Constraint<T> constraint) {
		constraints.add(constraint);
	}

	int getConstraintsCount() {
		return constraints.size();
	}

	Constraint<T> getConstraint(final int index) {
		return constraints.get(index);
	}

	public boolean solve() {
		boolean result = false;
		for (final Constraint<T> constraint : constraints) {
			final boolean changed = constraint.solve();
			result = changed || result;
		}
		return result;
	}

	@Override
	public String toString() {
		return "ConstraintNode [event=" + object + ", position=" + position + ", constraints=" + constraints + "]";
	}

}
