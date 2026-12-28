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
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

/**
 * Toolbar icon for the stem / beam direction buttons, matching the NWC look:
 * the same quarter-note glyph as the slur/tie buttons with a red arrow for the
 * stem direction.
 */
class StemDirectionIcon implements Icon {

	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;

	private static final String NOTE_GLYPH = "\uE1D5";
	private static final float STROKE_WIDTH = 1.0f;
	private static final double CENTER_X = 13.0;
	private static final double CENTER_Y = 16.0;
	private static final double STEM_X = 12.5;
	private static final double ARROW_START_Y = 22.0;
	private static final double ARROW_TIP_Y = 7.5;
	private static final double ARROW_HEAD_HALF_WIDTH = 3.5;
	private static final double ARROW_HEAD_HEIGHT = 5.5;

	private final SmuflIcon noteIcon;
	private final StemDirection direction;

	StemDirectionIcon(final MusicFont musicFont, final StemDirection direction) {
		noteIcon = new SmuflIcon(NOTE_GLYPH, musicFont.getFont(18.0), 20, 26, 20);
		this.direction = direction;
	}

	@Override
	public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
		final Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

			final Color arrowColor;
			if (c != null && !c.isEnabled()) {
				final Color disabledColor = UIManager.getColor("Button.disabledText");
				arrowColor = disabledColor != null ? disabledColor : Color.GRAY;
			} else {
				arrowColor = Color.RED;
			}

			final boolean down = direction == StemDirection.DOWN;
			final AffineTransform saved = g2.getTransform();
			if (down) {
				g2.rotate(Math.PI, x + CENTER_X, y + CENTER_Y);
			}

			g2.setColor(arrowColor);
			final double arrowX = x + STEM_X;
			final double tipY = y + ARROW_TIP_Y;
			final double baseY = tipY + ARROW_HEAD_HEIGHT;
			g2.draw(new Line2D.Double(arrowX, y + ARROW_START_Y, arrowX, baseY));
			final Path2D arrowHead = new Path2D.Double();
			arrowHead.moveTo(arrowX, tipY);
			arrowHead.lineTo(arrowX - ARROW_HEAD_HALF_WIDTH, baseY);
			arrowHead.lineTo(arrowX + ARROW_HEAD_HALF_WIDTH, baseY);
			arrowHead.closePath();
			g2.fill(arrowHead);

			// Same note glyph placement as SlurTieIcon so notehead size matches, but
			// clip out the glyph's black stem so only the red arrow stem is drawn.
			// Draw the notehead last so it sits above the stem in z-order.
			final Graphics2D noteGraphics = (Graphics2D) g2.create();
			try {
				noteGraphics.clip(new Rectangle2D.Double(x + 5.0, y + 19.2, 10.0, 10.0));
				noteIcon.paintIcon(c, noteGraphics, x, y + 2);
			} finally {
				noteGraphics.dispose();
			}

			g2.setTransform(saved);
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
