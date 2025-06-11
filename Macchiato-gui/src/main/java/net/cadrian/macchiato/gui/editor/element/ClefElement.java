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

import java.awt.Graphics2D;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.gui.editor.ScoreDrawContext;
import net.cadrian.macchiato.nwc.model.Clef;

public class ClefElement extends AbstractTimelessMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(ClefElement.class);

	private final Clef clef;
	private final int pos;
	private final MusicFont musicFont;
	private final String glyphs;

	public ClefElement(final long startTime, final ApplicationContext context, final Clef clef) {
		super(startTime);

		this.clef = clef;
		musicFont = context.getMusicFont();

		final Glyph clefGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("type={}, octave={}", clef.getType(), clef.getOctaveShift());
		switch (clef.getType()) {
		case TREBLE:
			pos = 2;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph("gClef");
			case OCTAVE_UP -> musicFont.getGlyph("gClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph("gClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case BASS:
			pos = 6;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph("fClef");
			case OCTAVE_UP -> musicFont.getGlyph("fClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph("fClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case ALTO:
			pos = 4;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph("cClef");
			case OCTAVE_UP -> musicFont.getGlyph("cClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph("cClef8vb");
			default -> throw new IllegalStateException("unexpected octave shift");
			};
			break;
		case TENOR:
			pos = 6;
			clefGlyph = switch (clef.getOctaveShift()) {
			case NONE -> musicFont.getGlyph("cClef");
			case OCTAVE_UP -> musicFont.getGlyph("cClef8va");
			case OCTAVE_DOWN -> musicFont.getGlyph("cClef8vb");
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
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom,
			final ScoreDrawContext sdc) {
		g2.setFont(musicFont.getFont(zoom));
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(pos, musicFont, zoom));
		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public String toString() {
		return "ClefElement [clef=" + clef + ", pos=" + pos + ", musicFont=" + musicFont + ", glyphs=" + glyphs
				+ ", toString()=" + super.toString() + "]";
	}

}
