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
package net.cadrian.macchiato.nwc.model;

public class MultiRestEndBar extends StandardBar implements Bar {

	private final MultiRestStartBar startBar;

	MultiRestEndBar(final MultiRestStartBar startBar) {
		// package only
		this.startBar = startBar;
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitMultiRestEndBar(this);
	}

	public MultiRestStartBar getStartBar() {
		return startBar;
	}

	@Override
	public String toString() {
		return "MultiRestEndBar [startBar=" + startBar + ", toString()=" + super.toString() + "]";
	}

}
