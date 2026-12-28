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

import java.util.ArrayList;
import java.util.List;

public abstract class VisibleElement implements VisitableElement {

	private Visibility visibility;
	private String color;
	private final List<Float> positions = new ArrayList<>();
	private boolean wide = false;

	protected VisibleElement() {
	}

	public Visibility getVisibility() {
		return visibility;
	}

	public void setVisibility(final Visibility visibility) {
		this.visibility = visibility;
	}

	public boolean isWide() {
		return wide;
	}

	public void setWide(final boolean wide) {
		this.wide = wide;
	}

	public String getColor() {
		return color;
	}

	public void setColor(final String color) {
		this.color = color;
	}

	public float getPosition(final int index) {
		return index < positions.size() ? positions.get(index) : 0;
	}

	public int getPositionCount() {
		return positions.size();
	}

	public void setPosition(final int index, final float position) {
		if (index >= maxPositionSize()) {
			throw new IllegalStateException("too many positions");
		}
		while (positions.size() <= index) {
			positions.add(0.0f);
		}
		positions.set(index, position);
	}

	public int getMaxPositionSize() {
		return maxPositionSize();
	}

	public void removePosition(final int index) {
		if (index < positions.size()) {
			positions.remove(index);
		}
	}

	public void insertPosition(final int index, final float position) {
		positions.add(index, position);
	}

	public void clearPositions() {
		positions.clear();
	}

	void copy(final VisibleElement element) {
		visibility = element.visibility;
		color = element.color;
		positions.addAll(element.positions);
	}

	protected int maxPositionSize() {
		return 1;
	}

	@Override
	public String toString() {
		return "VisibleElement [visibility=" + visibility + ", wide=" + wide + ", color=" + color + ", positions="
				+ positions + ", " + super.toString() + "]";
	}

}
