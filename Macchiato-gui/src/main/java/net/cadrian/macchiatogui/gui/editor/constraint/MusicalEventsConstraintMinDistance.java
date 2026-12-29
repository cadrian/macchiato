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
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;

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
		final double gap = zoom / (leftIsTimeless == rightIsTimeless ? 10 : 2);
		double leftRight = left.getObject().getPreferredWidth(viewerMode, zoom);
		if (left.getObject() instanceof final PositionedMusicalElement positioned) {
			leftRight = Math.max(leftRight, positioned.getLyricRightExtent(viewerMode, zoom));
		}
		double rightOverhang = 0;
		if (right.getObject() instanceof final PositionedMusicalElement positioned) {
			rightOverhang = Math.max(0, -positioned.getLyricLeftExtent(viewerMode, zoom));
			rightOverhang = Math.max(rightOverhang, positioned.getLeftOverhang(viewerMode, zoom));
		}
		minDistance = Math.max(leftRight + gap + rightOverhang,
				left.getObject().getPreferredWidth(viewerMode, zoom) + gap);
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
