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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class RestItem extends AbstractPositionedMusicalItem {

	private final String glyphs;
	private final int pos;
	private final StemDirection stemDirection;
	private final String ledgerLineGlyphs;

	public RestItem(final ApplicationContext context, final float restPosition, final Duration restDuration,
			final StemDirection stemDirection) {
		super(context, restPosition, restDuration);

		this.stemDirection = stemDirection;

		final NoteDuration duration = restDuration.getDuration();

		pos = switch (duration) {
		case WHOLE -> 6;
		default -> 4;
		};

		ledgerLineGlyphs = Character.toString(musicFont.getGlyph("legerLine").getCharacter());

		glyphs = getGlyphs(duration, musicFont);
	}

	public static String getGlyphs(final NoteDuration duration, final MusicFont musicFont) {
		final StringBuilder glyphs = new StringBuilder();

		final Glyph restGlyph = switch (duration) {
		case WHOLE -> musicFont.getGlyph("restWhole");
		case HALF -> musicFont.getGlyph("restHalf");
		case QUARTER -> musicFont.getGlyph("restQuarter");
		case EIGHTH -> musicFont.getGlyph("rest8th");
		case SIXTEENTH -> musicFont.getGlyph("rest16th");
		case THIRTY_SECOND -> musicFont.getGlyph("rest32rd");
		case SIXTY_FOURTH -> musicFont.getGlyph("rest64th");
		default -> throw new IllegalStateException("unexpected duration");
		};
		glyphs.append(restGlyph.getCharacter());

		return glyphs.toString();
	}

	@Override
	public void accept(final PositionedMusicalItemVisitor visitor) {
		visitor.visitRestItem(this);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final double posx = x;
		final double posy = y - EditorUtils.getPosition(itemPosition + pos, musicFont, zoom);

		// Draw the ledger line as NWC does: just as a "support" for the rest, only if
		// it is a whole or half rest
		switch (itemDuration.getDuration()) {
		case WHOLE, HALF:
			if (itemPosition < -4 || itemPosition > 4) {
				final GlyphVector gvExtra = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
						ledgerLineGlyphs);
				final Shape extraShape = gvExtra.getOutline((float) posx, (float) posy);
				g2.fill(extraShape);
			}
		default:
			// don't draw ledger lines for smaller rests
		}

		final GlyphVector gvExtra = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
		final Shape extraShape = gvExtra.getOutline((float) posx, (float) posy);
		g2.fill(extraShape);

		drawExtraGlyphs(g2, posx + EditorUtils.getWidth(glyphs, musicFont, zoom), y, pos - 4, zoom);
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public double getWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0
						: itemDuration.getDotted()
								* (EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10))
				+ EditorUtils.getDurationWidth(duration, zoom);
	}

	@Override
	public double getStemPositionX(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public double getNotePositionX(final double zoom) {
		return 0;
	}

	@Override
	public boolean hasStem() {
		return false;
	}

	public Duration getItemDuration() {
		return itemDuration;
	}

	// layout
	public void setPosition(final double position) {
		this.position = position;
	}

}
