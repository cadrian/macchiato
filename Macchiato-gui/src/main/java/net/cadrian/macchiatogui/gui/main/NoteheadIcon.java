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
import java.awt.geom.Line2D;

import javax.swing.Icon;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;

/**
 * Music-looking notehead icon: red SMuFL notehead with a black stem attached at
 * the glyph's right edge. Used by the toolbar button and shape menu.
 *
 * <p>Uses the same SMuFL note glyph size and placement as the stem-direction,
 * slur/tie and note-attribute toolbar icons.</p>
 */
public final class NoteheadIcon implements Icon {

	private static final int DOUBLE_SIDE_OFFSET_X = -4;
	private static final int DOUBLE_SIDE_OFFSET_Y = -3;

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

			final Color disabled = c != null && !c.isEnabled() ? disabledTextColor() : null;
			final Color headColor = disabled != null ? disabled : Color.RED;
			final Color stemColor = disabled != null ? disabled
					: c != null && c.getForeground() != null ? c.getForeground() : Color.BLACK;

			final boolean stemDown = shape == NoteheadShape.FA_ALT;
			final double noteheadCenterY = stemDown ? NoteGlyph.STEM_DOWN_NOTEHEAD_CENTER_Y
					: NoteGlyph.NOTEHEAD_CENTER_Y;
			final Shape outline = NoteGlyph.noteheadOutline(g2, musicFont, glyphChar(), x, y, noteheadCenterY);
			final Shape sideOutline = isDoubleNotehead()
					? NoteGlyph.noteheadOutline(g2, musicFont, diamondWhiteGlyph(), x + DOUBLE_SIDE_OFFSET_X,
							y + DOUBLE_SIDE_OFFSET_Y)
					: null;

			final double stemX = stemDown ? outline.getBounds2D().getMinX() : outline.getBounds2D().getMaxX();
			final double stemEndY = y + (stemDown ? NoteGlyph.STEM_BOTTOM_Y : NoteGlyph.STEM_TOP_Y);
			g2.setColor(stemColor);
			g2.setStroke(new BasicStroke(NoteGlyph.NOTEHEAD_STEM_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.draw(new Line2D.Double(stemX, y + noteheadCenterY, stemX, stemEndY));

			g2.setColor(headColor);
			if (shape == NoteheadShape.BLANK) {
				g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 2f, 2f }, 0f));
				g2.draw(outline);
			} else {
				if (sideOutline != null) {
					g2.fill(sideOutline);
				}
				g2.fill(outline);
			}
		} finally {
			g2.dispose();
		}
	}

	private boolean isDoubleNotehead() {
		return shape == NoteheadShape.NON_PITCHED || shape == NoteheadShape.DIAMOND;
	}

	private static Color disabledTextColor() {
		final Color disabled = UIManager.getColor("Button.disabledText");
		return disabled != null ? disabled : Color.GRAY;
	}

	private char diamondWhiteGlyph() {
		return musicFont.getGlyph("noteheadDiamondWhite").getCharacter();
	}

	private char glyphChar() {
		if (shape == NoteheadShape.STANDARD) {
			return musicFont.getGlyph("noteheadHalfFilled").getCharacter();
		}
		final String glyphName = switch (shape) {
		case X -> "noteheadXBlack";
		case HARMONIC -> "noteheadDiamondWhite";
		case DIAMOND -> "noteheadDiamondBlack";
		case NON_PITCHED -> "noteheadXBlack";
		case DO -> "noteShapeTriangleUpBlack";
		case RE -> "noteShapeMoonBlack";
		case MI -> "noteShapeDiamondBlack";
		case FA -> "noteShapeTriangleLeftBlack";
		case FA_ALT -> "noteShapeTriangleRightBlack";
		case SO -> "noteShapeRoundBlack";
		case LA -> "noteShapeSquareBlack";
		case TI -> "noteShapeTriangleRoundBlack";
		case BLANK, STANDARD -> "noteheadHalfFilled";
		};
		return musicFont.getGlyph(glyphName).getCharacter();
	}

	@Override
	public int getIconWidth() {
		return NoteGlyph.WIDTH;
	}

	@Override
	public int getIconHeight() {
		return NoteGlyph.HEIGHT;
	}
}
