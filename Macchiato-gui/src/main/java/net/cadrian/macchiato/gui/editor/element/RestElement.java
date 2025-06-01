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
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.Rest;

public class RestElement implements MeasureElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(RestElement.class);

	private final Rest rest;
	private final MusicFont musicFont;
	private final double preferredWidth;
	private final String glyphs;

	public RestElement(final ApplicationContext context, final Rest rest) {
		this.rest = rest;
		musicFont = context.getMusicFont();

		final Glyph restGlyph;

		final StringBuilder glyphs = new StringBuilder();

		switch (rest.getDuration().getDuration()) {
		case WHOLE:
			restGlyph = musicFont.getGlyph("restWhole");
			break;
		case HALF:
			restGlyph = musicFont.getGlyph("restHalf");
			break;
		case QUARTER:
			restGlyph = musicFont.getGlyph("restQuarter");
			break;
		case EIGHTH:
			restGlyph = musicFont.getGlyph("rest8th");
			break;
		case SIXTEENTH:
			restGlyph = musicFont.getGlyph("rest16th");
			break;
		case THIRTY_SECOND:
			restGlyph = musicFont.getGlyph("rest32rd");
			break;
		case SIXTY_FOURTH:
			restGlyph = musicFont.getGlyph("rest64th");
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(restGlyph.getCharacter());
		this.glyphs = glyphs.toString();

		preferredWidth = restGlyph.getWidth();
	}

	@Override
	public double getPreferredWidth() {
		return preferredWidth;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		// Note: x and y are already zoomed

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
		final int posy = (int) (y + .5 - (rest.getPosition() + 4) * (lineMetrics.getAscent() / 16));

		LOGGER.debug("note: ({},{})", posx, posy);
		g2.drawString(glyphs, posx, posy);
	}

}
