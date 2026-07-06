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
package net.cadrian.macchiato.gui.editor.element;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.gui.editor.ScoreDrawContext;
import net.cadrian.macchiato.gui.main.ThemeColor;
import net.cadrian.macchiato.nwc.model.Clef;

public class ClefElement extends AbstractTimelessMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(ClefElement.class);

	private final Clef clef;
	private final int pos;
	private final MusicFont musicFont;
	private final String glyphs;
	private final String ottavaGlyphs;

	public ClefElement(final long startTime, final ApplicationContext context, final Clef clef, final boolean small) {
		super(startTime, clef.getColor());

		this.clef = clef;
		musicFont = context.getMusicFont();

		final Glyph clefGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("type={}, octave={}", clef.getType(), clef.getOctaveShift());
		switch (clef.getType()) {
		case TREBLE:
			pos = 2;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph(small ? "gClefChange" : "gClef");
			case OCTAVE_UP -> musicFont.getGlyph(small ? "gClefChange" : "gClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph(small ? "gClefChange" : "gClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case BASS:
			pos = 6;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph(small ? "fClefChange" : "fClef");
			case OCTAVE_UP -> musicFont.getGlyph(small ? "fClefChange" : "fClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph(small ? "fClefChange" : "fClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case ALTO:
			pos = 4;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph(small ? "cClefChange" : "cClef");
			case OCTAVE_UP -> musicFont.getGlyph(small ? "cClefChange" : "cClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph(small ? "cClefChange" : "cClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case TENOR:
			pos = 6;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph(small ? "cClefChange" : "cClef");
			case OCTAVE_UP -> musicFont.getGlyph(small ? "cClefChange" : "cClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph(small ? "cClefChange" : "cClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case PERCUSSION:
			pos = 4;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph("unpitchedPercussionClef1");
			case OCTAVE_UP -> throw new IllegalStateException("percussion clef with octave up not supported");
			case OCTAVE_DOWN -> throw new IllegalStateException("percussion clef with octave down not supported");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		default:
			throw new IllegalStateException("unexpected clef");
		}
		if (clefGlyph != null) {
			glyphs.append(clefGlyph.getCharacter());
		}
		if (small) {
			// ottava
			ottavaGlyphs = switch (clef.getOctaveShift()) {
			case NONE -> null;
			case OCTAVE_UP, OCTAVE_DOWN -> Character.toString(musicFont.getGlyph("ottava").getCharacter());
			default -> throw new IllegalStateException("unexpected octave shift");
			};
		} else {
			ottavaGlyphs = null;
		}
		this.glyphs = glyphs.toString();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitClefElement(this);
	}

	public Clef getClef() {
		return clef;
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom,
			final ScoreDrawContext sdc) {
		final Font font = musicFont.getFont(zoom);
		g2.setFont(font);

		final String color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(ThemeColor.highlight(color).getColor());
		}

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(pos, musicFont, zoom));

		final FontRenderContext frc = g2.getFontRenderContext();
		final GlyphVector clefGV = font.createGlyphVector(frc, glyphs);
		final Shape clefShape = clefGV.getOutline(posx, posy);
		g2.fill(clefShape);

		if (ottavaGlyphs != null) {
			final Font font8 = musicFont.getFont(zoom / 2);
			g2.setFont(font8);

			final GlyphVector ottavaGV = font8.createGlyphVector(frc, ottavaGlyphs);
			final Rectangle2D clefBounds = clefGV.getVisualBounds();
			final Rectangle2D ottavaBounds = ottavaGV.getVisualBounds();

			final double ottavaX = posx + (clefBounds.getWidth() - ottavaBounds.getWidth()) / 2;
			final double ottavaY = switch (clef.getOctaveShift()) {
			case OCTAVE_UP -> posy + clefBounds.getY() - zoom / 10;
			case OCTAVE_DOWN -> posy + clefBounds.getMaxY() + ottavaBounds.getHeight() + zoom / 10;
			default -> throw new IllegalStateException("unexpected octave shift");
			};

			final Shape ottavaShape = ottavaGV.getOutline((float) ottavaX, (float) ottavaY);
			g2.fill(ottavaShape);
		}
	}

	@Override
	public String toString() {
		return "ClefElement [clef=" + clef + ", pos=" + pos + ", musicFont=" + musicFont + ", glyphs=" + glyphs
				+ ", toString()=" + super.toString() + "]";
	}

}
