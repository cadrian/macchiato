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
import net.cadrian.macchiato.nwc.model.Bar;

public class BarElement extends AbstractTimelessMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(BarElement.class);

	private final MusicFont musicFont;

	private final String glyphs;

	public BarElement(final long startTime, final ApplicationContext context, final Bar bar) {
		super(startTime);

		musicFont = context.getMusicFont();

		final Glyph barGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("style={}", bar.getStyle());
		switch (bar.getStyle()) {
		case SINGLE:
			barGlyph = musicFont.getGlyph("barlineSingle");
			break;
		case DOUBLE:
			barGlyph = musicFont.getGlyph("barlineDouble");
			break;
		case BROKEN_SINGLE:
			barGlyph = musicFont.getGlyph("barlineDashed");
			break;
		case BROKEN_DOUBLE:
			// Does not exist in SMuFL? Using dotted instead
			barGlyph = musicFont.getGlyph("barlineDotted");
			break;
		case MASTER_REPEAT_OPEN:
			barGlyph = musicFont.getGlyph("repeatLeft");
			break;
		case MASTER_REPEAT_CLOSE:
			barGlyph = musicFont.getGlyph("repeatRight");
			break;
		case LOCAL_REPEAT_OPEN:
			barGlyph = musicFont.getGlyph("leftRepeatSmall");
			break;
		case LOCAL_REPEAT_CLOSE:
			barGlyph = musicFont.getGlyph("rightRepeatSmall");
			break;
		case SECTION_OPEN:
			barGlyph = musicFont.getGlyph("barlineReverseFinal");
			break;
		case SECTION_CLOSE:
			barGlyph = musicFont.getGlyph("barlineFinal");
			break;
		case TRANSPARENT:
			barGlyph = null;
			break;
		default:
			throw new IllegalStateException("unexpected bar style");
		}
		if (barGlyph != null) {
			glyphs.append(barGlyph.getCharacter());
		}
		this.glyphs = glyphs.toString();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitBarElement(this);
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double remainingWidth,
			final double zoom) {
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5);
		g2.setFont(musicFont.getFont(zoom));
		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public String toString() {
		return "BarElement [musicFont=" + musicFont + ", glyphs=" + glyphs + ", toString()=" + super.toString() + "]";
	}

}
