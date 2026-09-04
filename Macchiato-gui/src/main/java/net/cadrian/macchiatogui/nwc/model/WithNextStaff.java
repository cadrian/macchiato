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

public class WithNextStaff {

	/** Orchestral Bracket */
	private boolean bracket;
	/** Grand Staff Brace */
	private boolean brace;
	/** Connect bars to next staff */
	private boolean connectBars;
	/** Layer staff with next staff */
	private boolean layer;

	WithNextStaff() {
		// package only
	}

	public boolean isBracket() {
		return bracket;
	}

	public void setBracket(final boolean bracket) {
		this.bracket = bracket;
	}

	public boolean isBrace() {
		return brace;
	}

	public void setBrace(final boolean brace) {
		this.brace = brace;
	}

	public boolean isConnectBars() {
		return connectBars;
	}

	public void setConnectBars(final boolean connectBars) {
		this.connectBars = connectBars;
	}

	public boolean isLayer() {
		return layer;
	}

	public void setLayer(final boolean layer) {
		this.layer = layer;
	}

}
