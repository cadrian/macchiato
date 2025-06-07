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

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.nwc.model.TimeSignature;

public class TimeSignatureElement extends AbstractTimelessMusicalElement {

	private final MusicFont musicFont;
	private final String glyphs;
	private final String numGlyphs;
	private final String denGlyphs;

	public TimeSignatureElement(final long startTime, final ApplicationContext context,
			final TimeSignature timeSignature) {
		super(startTime);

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
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTimeSignatureElement(this);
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
	public void draw(final Graphics2D g2, final double x, final double y, final double remainingWidth,
			final double zoom) {
		g2.setFont(musicFont.getFont(zoom));

		if (glyphs != null) {
			final int posx = (int) (x + .5);
			final int posy = (int) (y + .5 - EditorUtils.getPosition(4, musicFont, zoom));
			g2.drawString(glyphs, posx, posy);
		} else {
			final int numposx = (int) (x + .5);
			final int numposy = (int) (y + .5 - EditorUtils.getPosition(6, musicFont, zoom));
			g2.drawString(numGlyphs, numposx, numposy);

			final int denposx = (int) (x + .5);
			final int denposy = (int) (y + .5 - EditorUtils.getPosition(2, musicFont, zoom));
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

	@Override
	public String toString() {
		return "TimeSignatureElement [musicFont=" + musicFont + ", glyphs=" + glyphs + ", numGlyphs=" + numGlyphs
				+ ", denGlyphs=" + denGlyphs + ", toString()=" + super.toString() + "]";
	}

}
