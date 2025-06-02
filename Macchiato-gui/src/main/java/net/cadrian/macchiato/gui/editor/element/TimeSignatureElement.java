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

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.TimeSignature;

public class TimeSignatureElement implements MeasureElement {

	private final MusicFont musicFont;
	private final String glyphs;
	private final String numGlyphs;
	private final String denGlyphs;

	public TimeSignatureElement(final ApplicationContext context, final TimeSignature timeSignature) {
		musicFont = context.getMusicFont();

		switch (timeSignature.getSig()) {
		case COMMON_TIME:
			numGlyphs = denGlyphs = null;
			final Glyph ctGlyph = musicFont.getGlyph("timeSigCommon");
			glyphs = Character.toString(ctGlyph.getCharacter());
			break;
		case ALLA_BREVE:
			numGlyphs = denGlyphs = null;
			final Glyph abGlyph = musicFont.getGlyph("timeSigCutCommon");
			glyphs = Character.toString(abGlyph.getCharacter());
			break;
		case STANDARD:
			final StringBuilder numGlyphs = new StringBuilder();
			final StringBuilder denGlyphs = new StringBuilder();

			for (final char c : Integer.toString(timeSignature.getBeats()).toCharArray()) {
				numGlyphs.append(musicFont.getGlyph("timeSig" + c).getCharacter());
			}
			switch (timeSignature.getBeatValue()) {
			case WHOLE:
				denGlyphs.append(musicFont.getGlyph("timeSig1").getCharacter());
				break;
			case HALF:
				denGlyphs.append(musicFont.getGlyph("timeSig2").getCharacter());
				break;
			case QUARTER:
				denGlyphs.append(musicFont.getGlyph("timeSig4").getCharacter());
				break;
			case EIGHTH:
				denGlyphs.append(musicFont.getGlyph("timeSig8").getCharacter());
				break;
			case SIXTEENTH:
				denGlyphs.append(musicFont.getGlyph("timeSig1").getCharacter());
				denGlyphs.append(musicFont.getGlyph("timeSig6").getCharacter());
				break;
			case THIRTY_SECOND:
				denGlyphs.append(musicFont.getGlyph("timeSig3").getCharacter());
				denGlyphs.append(musicFont.getGlyph("timeSig2").getCharacter());
				break;
			case SIXTY_FOURTH:
				denGlyphs.append(musicFont.getGlyph("timeSig6").getCharacter());
				denGlyphs.append(musicFont.getGlyph("timeSig4").getCharacter());
				break;
			default:
				throw new IllegalStateException("Unsupported beat value");
			}

			this.numGlyphs = numGlyphs.toString();
			this.denGlyphs = denGlyphs.toString();
			glyphs = null;
			break;
		default:
			throw new IllegalStateException("Illegal time signature");
		}
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		if (glyphs != null) {
			return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
		}
		final double num = EditorUtils.getWidth(numGlyphs, musicFont, zoom) + zoom / 10;
		final double den = EditorUtils.getWidth(denGlyphs, musicFont, zoom) + zoom / 10;
		return Math.max(num, den);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		final Font font = musicFont.getFont(zoom);
		g2.setFont(font);

		final FontMetrics metrics = g2.getFontMetrics(font);
		final LineMetrics lineMetrics = metrics
				.getLineMetrics(Character.toString(musicFont.getGlyph("staff5Lines").getCharacter()), g2);

		if (glyphs != null) {
			final int posx = (int) (x + .5);
			final int posy = (int) (y + .5 - 4 * (lineMetrics.getAscent() / 16));

			g2.drawString(glyphs, posx, posy);
		} else {
			final int numposx = (int) (x + .5);
			final int denposx = (int) (x + .5);
			// 16 may feel magical... division by 4 because of the 4 intervals between the
			// five staff lines; division by two, again, because the position is for both
			// lines and interlines. There is yet another division by 2 I am not sure of.
			// Maybe because the staff only occupies half the place?
			// Oh, well...
			final int numposy = (int) (y + .5 - 6 * (lineMetrics.getAscent() / 16));
			final int denposy = (int) (y + .5 - 2 * (lineMetrics.getAscent() / 16));

			g2.drawString(numGlyphs, numposx, numposy);
			g2.drawString(denGlyphs, denposx, denposy);
		}
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		if (glyphs != null) {
			return EditorUtils.getWidth(glyphs, musicFont, zoom);
		}
		final double num = EditorUtils.getWidth(numGlyphs, musicFont, zoom);
		final double den = EditorUtils.getWidth(denGlyphs, musicFont, zoom);
		return Math.max(num, den);
	}

}
