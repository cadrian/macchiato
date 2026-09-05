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

import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

class SmuflIcon implements Icon {

	private final String glyph;
	private final Font font;
	private final int width;
	private final int height;
	private final int baselineY;

	SmuflIcon(final String glyph, final Font font, final int width, final int height, final int baselineY) {
		this.glyph = glyph;
		this.font = font;
		this.width = width;
		this.height = height;
		this.baselineY = baselineY;
	}

	@Override
	public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
		final Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(font);

		if (c != null && !c.isEnabled()) {
			final java.awt.Color disabledColor = javax.swing.UIManager.getColor("Button.disabledText");
			g2.setColor(disabledColor != null ? disabledColor : java.awt.Color.GRAY);
		} else {
			g2.setColor(c != null ? c.getForeground() : java.awt.Color.BLACK);
		}

		final int stringWidth = g2.getFontMetrics().stringWidth(glyph);
		final int drawX = x + (width - stringWidth) / 2;
		final int drawY = y + baselineY;

		g2.drawString(glyph, drawX, drawY);
		g2.dispose();
	}

	@Override
	public int getIconWidth() {
		return width;
	}

	@Override
	public int getIconHeight() {
		return height;
	}

}