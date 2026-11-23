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

import net.cadrian.macchiatogui.context.MusicFont;

/**
 * Toolbar icon for the slur / tie entry-mode buttons.
 *
 * <p>The note glyph is the same SMuFL quarter-note glyph used by the note
 * duration buttons; the slur/tie markings are drawn with the same quadratic
 * geometry as the score renderer (SMuFL defines slur/tie only as empty control
 * glyphs, so a single-glyph icon is not possible). The red markings follow the
 * NWC convention: the slur drops from under the note head, while the tie is an
 * upward half arc that starts just after the note head.</p>
 */
class SlurTieIcon implements Icon {

	enum Type {
		SLUR, TIE
	}

	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;

	private static final Color MARK_COLOR = Color.RED;

	// Same glyph / placement as NoteDurationButtons, so the note looks
	// identical to the other note-entry toolbar buttons.
	private static final String NOTE_GLYPH = "\uE1D5";

	private final SmuflIcon noteIcon;
	private final Type type;

	SlurTieIcon(final MusicFont musicFont, final Type type) {
		noteIcon = new SmuflIcon(NOTE_GLYPH, musicFont.getFont(18.0), 20, 26, 20);
		this.type = type;
	}

	@Override
	public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
		final Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

			final Color markColor;
			if (c != null && !c.isEnabled()) {
				final Color disabledColor = UIManager.getColor("Button.disabledText");
				markColor = disabledColor != null ? disabledColor : Color.GRAY;
			} else {
				markColor = MARK_COLOR;
			}

			// SMuFL quarter note, exactly as in the note duration buttons.
			noteIcon.paintIcon(c, g, x, y + 2);

			g2.setColor(markColor);
			if (type == Type.SLUR) {
				final double startX = x + 7;
				final double startY = y + 26;
				final double ctrlX = x + 15;
				final double ctrlY = y + 31;
				final double endX = x + 20;
				final double endY = y + 22;

				final Path2D slur = new Path2D.Double();
				slur.moveTo(startX, startY);
				slur.quadTo(ctrlX, ctrlY, endX, endY);
				g2.draw(slur);
			} else {
				final Path2D tie = new Path2D.Double();
				tie.moveTo(x + 15, y + 14);
				tie.quadTo(x + 19, y + 6, x + 25, y + 9);
				g2.draw(tie);
			}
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
