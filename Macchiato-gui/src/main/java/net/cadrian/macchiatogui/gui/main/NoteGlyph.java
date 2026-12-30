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

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

import net.cadrian.macchiatogui.context.MusicFont;

/**
 * Shared SMuFL note geometry for the notes-toolbar icons.
 *
 * <p>The note glyph is the same quarter note used by the duration and
 * slur/tie buttons, placed on the same 20x26 grid so every toolbar icon has
 * the same notehead size and position.</p>
 */
final class NoteGlyph {

	static final int WIDTH = 26;
	static final int HEIGHT = 32;

	static final String QUARTER_GLYPH = "\uE1D5";
	static final float FONT_SIZE = 18.0f;
	static final int SMUFL_ICON_WIDTH = 20;
	static final int SMUFL_ICON_HEIGHT = 26;
	static final int SMUFL_BASELINE_Y = 20;
	static final double NOTE_DRAW_Y = 2.0;
	static final double NOTEHEAD_CENTER_Y = NOTE_DRAW_Y + SMUFL_BASELINE_Y;
	static final double NOTEHEAD_CLIP_X = 5.0;
	static final double NOTEHEAD_CLIP_Y = 19.2;
	static final double NOTEHEAD_CLIP_SIZE = 10.0;
	static final double STEM_TOP_Y = 7.5;
	static final double STEM_DOWN_NOTEHEAD_CENTER_Y = HEIGHT - NOTEHEAD_CENTER_Y;
	static final double STEM_BOTTOM_Y = HEIGHT - STEM_TOP_Y;
	static final float STROKE_WIDTH = 1.0f;
	static final float NOTEHEAD_STEM_WIDTH = 0.75f;

	private NoteGlyph() {
	}

	static SmuflIcon quarterIcon(final MusicFont musicFont) {
		return new SmuflIcon(QUARTER_GLYPH, musicFont.getFont(FONT_SIZE), SMUFL_ICON_WIDTH, SMUFL_ICON_HEIGHT,
				SMUFL_BASELINE_Y);
	}

	static Shape noteheadOutline(final Graphics2D g2, final MusicFont musicFont, final char glyph, final int x,
			final int y) {
		return noteheadOutline(g2, musicFont, glyph, x, y, NOTEHEAD_CENTER_Y);
	}

	static Shape noteheadOutline(final Graphics2D g2, final MusicFont musicFont, final char glyph, final int x,
			final int y, final double noteheadCenterY) {
		final Font font = musicFont.getFont(FONT_SIZE);
		final String text = Character.toString(glyph);
		final GlyphVector glyphVector = font.createGlyphVector(g2.getFontRenderContext(), text);
		final int stringWidth = g2.getFontMetrics(font).stringWidth(text);
		final double drawX = x + (SMUFL_ICON_WIDTH - stringWidth) / 2.0;
		final double baselineY = y + noteheadCenterY;
		final AffineTransform transform = AffineTransform.getTranslateInstance(drawX, baselineY);
		return transform.createTransformedShape(glyphVector.getOutline());
	}

	static Rectangle2D noteheadClip(final int x, final int y) {
		return new Rectangle2D.Double(x + NOTEHEAD_CLIP_X, y + NOTEHEAD_CLIP_Y, NOTEHEAD_CLIP_SIZE,
				NOTEHEAD_CLIP_SIZE);
	}
}
