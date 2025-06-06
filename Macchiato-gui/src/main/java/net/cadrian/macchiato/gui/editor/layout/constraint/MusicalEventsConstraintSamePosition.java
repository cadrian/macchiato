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

class MusicalEventsConstraintSamePosition implements Constraint<MusicalEvent> {
	private final ConstraintNode<MusicalEvent> left;
	private final ConstraintNode<MusicalEvent> right;

	MusicalEventsConstraintSamePosition(final ConstraintNode<MusicalEvent> left,
			final ConstraintNode<MusicalEvent> right) {
		this.left = left;
		this.right = right;
	}

	@Override
	public boolean solve() {
		if (right.getPosition() < left.getPosition()) {
			right.setPosition(left.getPosition());
			return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return "ConstraintSamePosition [left=" + left.getObject() + ", right=" + right.getObject() + "]";
	}

}
