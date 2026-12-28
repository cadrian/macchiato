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

public enum TextJustify {

	LEFT("Left"), CENTER("Center"), RIGHT("Right");

	private final String label;

	TextJustify(final String label) {
		this.label = label;
	}

	public static TextJustify of(final String value) {
		for (final TextJustify justify : values()) {
			if (justify.name().equalsIgnoreCase(value) || justify.label.equalsIgnoreCase(value)) {
				return justify;
			}
		}
		return null;
	}

	@Override
	public String toString() {
		return label;
	}

}
