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
package net.cadrian.macchiatogui.gui.editor;

/**
 * Tuplet definition: {@code notes} written notes in the time of {@code time}
 * normal notes. Step 2 uses the NWC triplet {@code (3, 2)}; Step 3 extends this
 * explicit ratio with the duplet {@code (2, 3)}.
 */
public record TupletSpec(int notes, int time) {

	public static final TupletSpec TRIPLET = new TupletSpec(3, 2);
	public static final TupletSpec DUPLET = new TupletSpec(2, 3);

	public TupletSpec {
		if (notes < 2) {
			throw new IllegalArgumentException("tuplet must have at least 2 notes");
		}
		if (time < 1) {
			throw new IllegalArgumentException("tuplet time must be positive");
		}
	}

}
