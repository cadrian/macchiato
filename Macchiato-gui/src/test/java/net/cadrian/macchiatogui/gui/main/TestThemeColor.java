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
package net.cadrian.macchiatogui.gui.main;

import static org.junit.Assert.assertEquals;

import java.awt.Color;

import org.junit.Test;

public class TestThemeColor {

	@Test
	public void parseColorPreservesArgbBytes() {
		final Color color = ThemeColor.parseColor("ff009933");
		assertEquals(0xFF, color.getAlpha());
		assertEquals(0x00, color.getRed());
		assertEquals(0x99, color.getGreen());
		assertEquals(0x33, color.getBlue());
	}

}
