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

public class Ending extends VisibleElement {

	private final List<Integer> endings = new ArrayList<>();

	public Ending() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitEnding(this);
	}

	public List<Integer> getEndings() {
		return endings;
	}

	public void setEndings(final List<Integer> endings) {
		this.endings.clear();
		this.endings.addAll(endings);
	}

}