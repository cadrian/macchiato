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

public enum TextPlacement {

	BEST_FIT_FORWARD("Best fit forward", "BestFitForward"), AT_NEXT_NOTE("At next note", "AtNextNote"),
	AS_STAFF_SIGNATURE("As staff signature", "AsStaffSignature");

	private final String label;
	private final String nwcValue;

	TextPlacement(final String label, final String nwcValue) {
		this.label = label;
		this.nwcValue = nwcValue;
	}

	public String getNwcValue() {
		return nwcValue;
	}

	public static TextPlacement of(final String value) {
		for (final TextPlacement placement : values()) {
			if (placement.nwcValue.equalsIgnoreCase(value) || placement.name().equalsIgnoreCase(value)) {
				return placement;
			}
		}
		return null;
	}

	@Override
	public String toString() {
		return label;
	}

}
