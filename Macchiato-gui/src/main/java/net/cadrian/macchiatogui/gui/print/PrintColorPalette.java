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
package net.cadrian.macchiatogui.gui.print;

import java.awt.Color;

/**
 * Fixed print palette: independent from the editor light/dark theme.
 */
public final class PrintColorPalette {

	public static final Color INK = Color.BLACK;

	private static final Color[] HIGHLIGHTS = { Color.BLACK, new Color(0xFF0000), new Color(0x008000),
			new Color(0x0000FF), new Color(0xFFA500), new Color(0x800080), new Color(0x008080),
			new Color(0x808080) };

	private PrintColorPalette() {
		// utility class
	}

	/**
	 * Resolve an NWC element color token ("1".."7", "Highlight 2", ...) to a fixed
	 * print color. Default/none returns {@code null} so callers inherit the ink.
	 */
	public static Color resolve(final String colorName) {
		if (colorName == null || colorName.isBlank() || "Default".equals(colorName)) {
			return null;
		}
		final String number = colorName.startsWith("Highlight ") ? colorName.substring("Highlight ".length())
				: colorName;
		try {
			final int index = Integer.parseInt(number);
			if (index >= 1 && index < HIGHLIGHTS.length) {
				return HIGHLIGHTS[index];
			}
		} catch (final NumberFormatException e) {
			// unknown token falls through to ink
		}
		return INK;
	}

}
