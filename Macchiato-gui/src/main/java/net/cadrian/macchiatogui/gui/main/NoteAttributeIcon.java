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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem;

class NoteAttributeIcon implements Icon {

	enum Type {
		DOTTED, DOUBLE_DOTTED, STACCATO, STACCATISSIMO, TENUTO, ACCENT, MARCATO, GRACE
	}

	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;
	private static final String NOTE_GLYPH = "\uE1D5";
	private static final String HALF_NOTE_GLYPH = "\uE1D3";
	private static final String GRACE_GLYPH = "\uE1D7";
	private static final double ATTRIBUTE_NOTE_SCALE = 0.65;

	private final SmuflIcon noteIcon;
	private final SmuflIcon halfNoteIcon;
	private final SmuflIcon graceIcon;
	private final Type type;

	NoteAttributeIcon(final MusicFont musicFont, final Type type) {
		noteIcon = new SmuflIcon(NOTE_GLYPH, musicFont.getFont(18.0), 20, 26, 20);
		halfNoteIcon = new SmuflIcon(HALF_NOTE_GLYPH, musicFont.getFont(18.0), 20, 26, 20);
		graceIcon = new SmuflIcon(GRACE_GLYPH, musicFont.getFont(18.0 * NoteHeadItem.GRACE_SCALE), 14, 26, 20);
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
				markColor = Color.RED;
			}

			if (type == Type.GRACE) {
				final Component graceComponent = new Component() {
					private static final long serialVersionUID = 1L;

					@Override
					public Color getForeground() {
						return markColor;
					}

					@Override
					public boolean isEnabled() {
						return c == null || c.isEnabled();
					}
				};
				graceIcon.paintIcon(graceComponent, g2, x + 1, y - 3);
				halfNoteIcon.paintIcon(c, g2, x + 6, y + 2);
				return;
			}

			if (type == Type.STACCATO || type == Type.STACCATISSIMO || type == Type.TENUTO
					|| type == Type.ACCENT || type == Type.MARCATO) {
				drawSmallDownStemNote(g2, c, x, y);
			} else {
				noteIcon.paintIcon(c, g2, x, y + 2);
			}
			g2.setColor(markColor);

			switch (type) {
			case DOTTED -> drawDot(g2, x + 16.0, y + 22.0);
			case DOUBLE_DOTTED -> {
				drawDot(g2, x + 16.0, y + 22.0);
				drawDot(g2, x + 19.5, y + 22.0);
			}
			case STACCATO -> drawDot(g2, x + 13.5, y + 11.5);
			case STACCATISSIMO -> {
				final Path2D wedge = new Path2D.Double();
				wedge.moveTo(x + 8.0, y + 7.8);
				wedge.lineTo(x + 12.5, y + 10.5);
				wedge.lineTo(x + 16.5, y + 7.8);
				g2.draw(wedge);
			}
			case MARCATO -> {
				final Path2D marcato = new Path2D.Double();
				marcato.moveTo(x + 8.0, y + 14.0);
				marcato.lineTo(x + 12.5, y + 8.0);
				marcato.lineTo(x + 16.5, y + 14.0);
				g2.draw(marcato);
			}
			case TENUTO -> g2.draw(new Line2D.Double(x + 8.5, y + 11.5, x + 15.5, y + 11.5));
			case ACCENT -> {
				final Path2D accent = new Path2D.Double();
				accent.moveTo(x + 8.5, y + 8.5);
				accent.lineTo(x + 15.5, y + 11.5);
				accent.lineTo(x + 8.5, y + 14.5);
				g2.draw(accent);
			}
			default -> {
				// GRACE handled above
			}
			}
		} finally {
			g2.dispose();
		}
	}

	private void drawDot(final Graphics2D g2, final double cx, final double cy) {
		g2.fill(new Ellipse2D.Double(cx - 1.5, cy - 1.5, 3.0, 3.0));
	}

	private void drawSmallDownStemNote(final Graphics2D g2, final Component c, final int x, final int y) {
		final Graphics2D noteGraphics = (Graphics2D) g2.create();
		try {
			final AffineTransform transform = new AffineTransform();
			transform.translate(x + 14.0, y + 22.5);
			transform.scale(-ATTRIBUTE_NOTE_SCALE, -ATTRIBUTE_NOTE_SCALE);
			transform.translate(-(x + 10.0), -(y + 15.25));
			noteGraphics.transform(transform);
			noteIcon.paintIcon(c, noteGraphics, x, y + 2);
		} finally {
			noteGraphics.dispose();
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
