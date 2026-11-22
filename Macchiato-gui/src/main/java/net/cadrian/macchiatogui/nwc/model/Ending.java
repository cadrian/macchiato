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

	private final List<String> endings = new ArrayList<>();
	private String text;
	private boolean nwcCompat;
	private boolean closedBracket;
	private int bracketHeight = 4;
	private int verticalOffset;

	public Ending() {
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitEnding(this);
	}

	public List<String> getEndings() {
		return endings;
	}

	public void setEndings(final List<String> endings) {
		this.endings.clear();
		this.endings.addAll(endings);
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public boolean isNwcCompat() {
		return nwcCompat;
	}

	public void setNwcCompat(final boolean nwcCompat) {
		this.nwcCompat = nwcCompat;
	}

	public boolean isClosedBracket() {
		return closedBracket;
	}

	public void setClosedBracket(final boolean closedBracket) {
		this.closedBracket = closedBracket;
	}

	public int getBracketHeight() {
		return bracketHeight;
	}

	public void setBracketHeight(final int bracketHeight) {
		this.bracketHeight = bracketHeight;
	}

	public int getVerticalOffset() {
		return verticalOffset;
	}

	public void setVerticalOffset(final int verticalOffset) {
		this.verticalOffset = verticalOffset;
	}

}