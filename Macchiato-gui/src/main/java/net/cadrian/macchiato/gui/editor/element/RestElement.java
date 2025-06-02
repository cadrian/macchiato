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
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.Rest;

public class RestElement implements MeasureElement {

	private final Rest rest;
	private final int pos;
	private final MusicFont musicFont;
	private final String glyphs;

	public RestElement(final ApplicationContext context, final Rest rest) {
		this.rest = rest;
		musicFont = context.getMusicFont();

		final Glyph restGlyph;

		final StringBuilder glyphs = new StringBuilder();

		switch (rest.getDuration().getDuration()) {
		case WHOLE:
			pos = 6;
			restGlyph = musicFont.getGlyph("restWhole");
			break;
		case HALF:
			pos = 4;
			restGlyph = musicFont.getGlyph("restHalf");
			break;
		case QUARTER:
			pos = 4;
			restGlyph = musicFont.getGlyph("restQuarter");
			break;
		case EIGHTH:
			pos = 4;
			restGlyph = musicFont.getGlyph("rest8th");
			break;
		case SIXTEENTH:
			pos = 4;
			restGlyph = musicFont.getGlyph("rest16th");
			break;
		case THIRTY_SECOND:
			pos = 4;
			restGlyph = musicFont.getGlyph("rest32rd");
			break;
		case SIXTY_FOURTH:
			pos = 4;
			restGlyph = musicFont.getGlyph("rest64th");
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(restGlyph.getCharacter());
		this.glyphs = glyphs.toString();
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, double remainingWidth, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(rest.getPosition() + pos, musicFont, zoom));
		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

}
