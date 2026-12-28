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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.nwc.model.HairPin;

class HairpinIcon implements Icon {

	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;

	private final HairPin type;

	HairpinIcon(final HairPin type) {
		this.type = type;
	}

	@Override
	public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
		final Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			Color color;
			if (c != null && !c.isEnabled()) {
				final Color disabled = UIManager.getColor("Button.disabledText");
				color = disabled != null ? disabled : Color.GRAY;
			} else {
				color = c != null ? c.getForeground() : Color.BLACK;
			}
			g2.setColor(color);
			final double midY = y + 16;
			final Path2D wedge = new Path2D.Double();
			if (type == HairPin.CRESCENDO) {
				wedge.moveTo(x + 5, midY);
				wedge.lineTo(x + 21, midY - 5);
				wedge.moveTo(x + 5, midY);
				wedge.lineTo(x + 21, midY + 5);
			} else {
				wedge.moveTo(x + 5, midY - 5);
				wedge.lineTo(x + 21, midY);
				wedge.moveTo(x + 5, midY + 5);
				wedge.lineTo(x + 21, midY);
			}
			g2.draw(wedge);
		} finally {
			g2.dispose();
		}
	}

	@Override
	public int getIconWidth() {
		return WIDTH;
	}

	@Override
	public int getIconHeight() {
		return HEIGHT;
	}

}
