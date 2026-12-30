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
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;

/**
 * Music-looking notehead icon: red SMuFL notehead with a black stem attached at
 * the glyph's right edge. Used by the toolbar button and shape menu.
 */
public final class NoteheadIcon implements Icon {
	private static final int WIDTH = 26;
	private static final int HEIGHT = 32;
	private static final double NOTEHEAD_WIDTH = 12.0;
	private static final double LEFT = 6.0;
	private static final double CENTER_Y_OFFSET = 21.0;
	private static final float STEM_WIDTH = 1.0f;

	private final MusicFont musicFont;
	private NoteheadShape shape;

	public NoteheadIcon(final MusicFont musicFont, final NoteheadShape shape) {
		this.musicFont = musicFont;
		this.shape = shape == null ? NoteheadShape.STANDARD : shape;
	}

	public void setShape(final NoteheadShape shape) {
		this.shape = shape == null ? NoteheadShape.STANDARD : shape;
	}

	@Override
	public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
		final Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			final Color disabled = c != null && !c.isEnabled() ? UIManager.getColor("Button.disabledText") : null;
			final Color headColor = disabled != null ? disabled : Color.RED;
			final Color stemColor = disabled != null ? disabled : Color.BLACK;
			final double centerY = y + CENTER_Y_OFFSET;
			final double right = x + LEFT + NOTEHEAD_WIDTH;
			if (shape == NoteheadShape.BLANK) {
				g2.setColor(headColor);
				g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 2f, 2f }, 0f));
				g2.drawOval((int) Math.round(x + LEFT), (int) Math.round(centerY - 4.5),
						(int) Math.round(NOTEHEAD_WIDTH), 9);
			} else {
				final GlyphVector glyphVector = musicFont.getFont(24.0)
						.createGlyphVector(g2.getFontRenderContext(), Character.toString(glyphChar()));
				final Shape outline = glyphVector.getOutline();
				final Rectangle2D bounds = outline.getBounds2D();
				final double scale = NOTEHEAD_WIDTH / bounds.getWidth();
				final AffineTransform transform = new AffineTransform();
				transform.translate(x + LEFT - bounds.getMinX() * scale,
						centerY - bounds.getHeight() * scale / 2.0 - bounds.getMinY() * scale);
				transform.scale(scale, scale);
				g2.setColor(headColor);
				g2.fill(transform.createTransformedShape(outline));
			}
			g2.setColor(stemColor);
			g2.setStroke(new BasicStroke(STEM_WIDTH, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g2.drawLine((int) Math.round(right), (int) Math.round(centerY),
					(int) Math.round(right), (int) Math.round(y + 5.0));
		} finally {
			g2.dispose();
		}
	}

	private char glyphChar() {
		if (shape == NoteheadShape.STANDARD) {
			return musicFont.getGlyph("noteheadHalfFilled").getCharacter();
		}
		final String glyphName = switch (shape) {
		case X -> "noteheadXBlack";
		case DIAMOND -> "noteheadDiamondBlack";
		case NON_PITCHED -> "noteheadSlashHorizontalEnds";
		case DO -> "noteShapeRoundBlack";
		case RE -> "noteShapeDiamondBlack";
		case MI -> "noteShapeSquareBlack";
		case FA -> "noteShapeTriangleUpBlack";
		case FA_ALT -> "noteShapeTriangleRoundBlack";
		case SO -> "noteShapeTriangleRightBlack";
		case LA -> "noteShapeTriangleLeftBlack";
		case TI -> "noteShapeKeystoneBlack";
		case BLANK, STANDARD -> "noteheadHalfFilled";
		};
		return musicFont.getGlyph(glyphName).getCharacter();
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
