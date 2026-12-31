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
package net.cadrian.macchiatogui.nwc.model;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

public class Marker extends VisibleElement {

	private EnumSet<MarkerTarget> targets = EnumSet.of(MarkerTarget.ARTICULATION);

	public Marker() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitMarker(this);
	}

	public Set<MarkerTarget> getTargets() {
		return EnumSet.copyOf(targets);
	}

	public void setTargets(final Collection<MarkerTarget> targets) {
		this.targets = targets == null || targets.isEmpty() ? EnumSet.of(MarkerTarget.ARTICULATION)
				: EnumSet.copyOf(targets);
	}

	public boolean isTarget(final MarkerTarget target) {
		return targets.contains(target);
	}

	public float getPosition() {
		return getPosition(0);
	}

	public void setPosition(final float position) {
		setPosition(0, position);
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final Marker marker) {
			targets = EnumSet.copyOf(marker.targets);
		}
	}

	@Override
	public String toString() {
		return "Marker [targets=" + targets + ", position=" + getPosition() + "]";
	}

}
