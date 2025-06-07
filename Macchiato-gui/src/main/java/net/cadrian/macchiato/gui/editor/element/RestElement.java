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

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.Rest;

public class RestElement extends AbstractTimedMusicalElement {

	private final Rest rest;
	private final int pos;
	private final MusicFont musicFont;
	private final String glyphs;

	public RestElement(final long startTime, final ApplicationContext context, final Rest rest) {
		super(startTime);

		this.rest = rest;
		musicFont = context.getMusicFont();

		final Glyph restGlyph;

		final StringBuilder glyphs = new StringBuilder();

		final Duration restDuration = rest.getDuration();
		final long num;
		final long den;
		if (restDuration.isDotted()) {
			num = 3;
			den = 2;
		} else {
			den = restDuration.getTupletDivisor();
			if (den == 1) {
				num = 1;
			} else {
				num = Long.highestOneBit(den - 1);
			}
		}

		switch (restDuration.getDuration()) {
		case WHOLE:
			setDuration(DURATION_WHOLE * num / den);
			pos = 6;
			restGlyph = musicFont.getGlyph("restWhole");
			break;
		case HALF:
			setDuration(DURATION_HALF * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("restHalf");
			break;
		case QUARTER:
			setDuration(DURATION_QUARTER * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("restQuarter");
			break;
		case EIGHTH:
			setDuration(DURATION_EIGHTH * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("rest8th");
			break;
		case SIXTEENTH:
			setDuration(DURATION_SIXTEENTH * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("rest16th");
			break;
		case THIRTY_SECOND:
			setDuration(DURATION_THIRTY_SECOND * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("rest32rd");
			break;
		case SIXTY_FOURTH:
			setDuration(DURATION_SIXTY_FOURTH * num / den);
			pos = 4;
			restGlyph = musicFont.getGlyph("rest64th");
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(restGlyph.getCharacter());
		if (restDuration.isDotted()) {
			glyphs.append(musicFont.getGlyph("augmentationDot").getCharacter());
		}
		this.glyphs = glyphs.toString();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitRestElement(this);
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double remainingWidth,
			final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final int restPosition = rest.getPosition();
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(restPosition + pos, musicFont, zoom));

		switch (rest.getDuration().getDuration()) {
		case WHOLE:
		case HALF:
			// Draw the ledger line as NWC does: just as a "support" for the rest, only if
			// it is a whole or half rest
			if (restPosition < -4) {
				g2.drawString(Character.toString(musicFont.getGlyph("legerLine").getCharacter()), posx, posy);
			} else if (restPosition > 4) {
				g2.drawString(Character.toString(musicFont.getGlyph("legerLine").getCharacter()), posx, posy);
			}
			break;
		default:
			// don't draw ledger lines for smaller rests
		}

		g2.drawString(glyphs, posx, posy);

		final Font defaultFont = Font.decode(null);
		g2.setFont(defaultFont);
		g2.setColor(Color.red);
		g2.drawString(Long.toString(getStartTime()), posx,
				(int) (y + .5 - EditorUtils.getPosition(restPosition + pos + 2, musicFont, zoom)));
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public String toString() {
		return "RestElement [rest=" + rest + ", pos=" + pos + ", musicFont=" + musicFont + ", glyphs=" + glyphs
				+ ", toString()=" + super.toString() + "]";
	}

}
