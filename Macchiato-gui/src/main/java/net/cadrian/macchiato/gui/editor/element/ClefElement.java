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
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.LineMetrics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.Clef;

public class ClefElement implements MeasureElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(ClefElement.class);

	private final Clef clef;
	private final int pos;
	private final MusicFont musicFont;
	private final String glyphs;

	public ClefElement(final ApplicationContext context, final Clef clef) {
		this.clef = clef;
		musicFont = context.getMusicFont();

		final Glyph clefGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("type={}, octave={}", clef.getType(), clef.getOctaveShift());
		switch (clef.getType()) {
		case TREBLE:
			pos = 2;
			switch (clef.getOctaveShift()) {
			case NONE:
				clefGlyph = musicFont.getGlyph("gClef");
				break;
			case OCTAVE_UP:
				clefGlyph = musicFont.getGlyph("gClef8va");
				break;
			case OCTAVE_DOWN:
				clefGlyph = musicFont.getGlyph("gClef8vb");
				break;
			default:
				throw new IllegalStateException("unexpected octave shift");
			}
			break;
		case BASS:
			pos = 6;
			switch (clef.getOctaveShift()) {
			case NONE:
				clefGlyph = musicFont.getGlyph("fClef");
				break;
			case OCTAVE_UP:
				clefGlyph = musicFont.getGlyph("fClef8va");
				break;
			case OCTAVE_DOWN:
				clefGlyph = musicFont.getGlyph("fClef8vb");
				break;
			default:
				throw new IllegalStateException("unexpected octave shift");
			}
			break;
		case ALTO:
			pos = 4;
			switch (clef.getOctaveShift()) {
			case NONE:
				clefGlyph = musicFont.getGlyph("cClef");
				break;
			case OCTAVE_UP:
				clefGlyph = musicFont.getGlyph("cClef8va");
				break;
			case OCTAVE_DOWN:
				clefGlyph = musicFont.getGlyph("cClef8vb");
				break;
			default:
				throw new IllegalStateException("unexpected octave shift");
			}
			break;
		case TENOR:
			pos = 6;
			switch (clef.getOctaveShift()) {
			case NONE:
				clefGlyph = musicFont.getGlyph("cClef");
				break;
			case OCTAVE_UP:
				clefGlyph = musicFont.getGlyph("cClef8va");
				break;
			case OCTAVE_DOWN:
				clefGlyph = musicFont.getGlyph("cClef8vb");
				break;
			default:
				throw new IllegalStateException("unexpected octave shift");
			}
			break;
		case PERCUSSION:
			pos = 4;
			switch (clef.getOctaveShift()) {
			case NONE:
				clefGlyph = musicFont.getGlyph("unpitchedPercussionClef1");
				break;
			case OCTAVE_UP:
				throw new IllegalStateException("percussion clef with octave up not supported");
			case OCTAVE_DOWN:
				throw new IllegalStateException("percussion clef with octave down not supported");
			default:
				throw new IllegalStateException("unexpected octave shift");
			}
			break;
		default:
			throw new IllegalStateException("unexpected clef");
		}
		if (clefGlyph != null) {
			glyphs.append(clefGlyph.getCharacter());
		}
		this.glyphs = glyphs.toString();

	}

	public Clef getClef() {
		return clef;
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		final Font font = musicFont.getFont(zoom);
		g2.setFont(font);

		final FontMetrics metrics = g2.getFontMetrics(font);
		final LineMetrics lineMetrics = metrics
				.getLineMetrics(Character.toString(musicFont.getGlyph("staff5Lines").getCharacter()), g2);

		final int posx = (int) (x + .5);
		// 16 may feel magical... division by 4 because of the 4 intervals between the
		// five staff lines; division by two, again, because the position is for both
		// lines and interlines. There is yet another division by 2 I am not sure of.
		// Maybe because the staff only occupies half the place?
		// Oh, well...
		final int posy = (int) (y + .5 - pos * (lineMetrics.getAscent() / 16));

		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

}
