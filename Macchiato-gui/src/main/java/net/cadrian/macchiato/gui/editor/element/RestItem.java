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
import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public class RestItem implements PositionedMusicalItem {

	private final long duration;

	private final MusicFont musicFont;
	private final String glyphs;
	private final String extraGlyphs;
	private String ledgerLineGlyphs;
	private final Duration restDuration;
	private final int restPosition;
	private final int pos;
	private final StemDirection stemDirection;

	private double position;

	public RestItem(final ApplicationContext context, final int restPosition, final Duration restDuration,
			final StemDirection stemDirection) {
		musicFont = context.getMusicFont();
		this.restDuration = restDuration;
		this.restPosition = restPosition;
		this.stemDirection = stemDirection;

		final long num;
		final long den;
		switch (restDuration.getDotted()) {
		case 0:
			den = restDuration.getTupletDivisor();
			if (den == 1) {
				num = 1;
			} else {
				num = Long.highestOneBit(den - 1);
			}
			break;
		case 1:
			num = 3;
			den = 2;
			break;
		case 2:
			num = 9;
			den = 4;
			break;
		default:
			throw new IllegalStateException("unexpected dotted value");
		}

		final Glyph restGlyph;

		final StringBuilder glyphs = new StringBuilder();
		final StringBuilder extraGlyphs = new StringBuilder();

		restGlyph = switch (restDuration.getDuration()) {
		case WHOLE -> {
			duration = MusicalEvent.DURATION_WHOLE * num / den;
			pos = 6;
			yield musicFont.getGlyph("restWhole");
		}
		case HALF -> {
			duration = MusicalEvent.DURATION_HALF * num / den;
			pos = 4;
			yield musicFont.getGlyph("restHalf");
		}
		case QUARTER -> {
			duration = MusicalEvent.DURATION_QUARTER * num / den;
			pos = 4;
			yield musicFont.getGlyph("restQuarter");
		}
		case EIGHTH -> {
			duration = MusicalEvent.DURATION_EIGHTH * num / den;
			pos = 4;
			yield musicFont.getGlyph("rest8th");
		}
		case SIXTEENTH -> {
			duration = MusicalEvent.DURATION_SIXTEENTH * num / den;
			pos = 4;
			yield musicFont.getGlyph("rest16th");
		}
		case THIRTY_SECOND -> {
			duration = MusicalEvent.DURATION_THIRTY_SECOND * num / den;
			pos = 4;
			yield musicFont.getGlyph("rest32rd");
		}
		case SIXTY_FOURTH -> {
			duration = MusicalEvent.DURATION_SIXTY_FOURTH * num / den;
			pos = 4;
			yield musicFont.getGlyph("rest64th");
		}
		default -> throw new IllegalStateException("unexpected duration");
		};
		glyphs.append(restGlyph.getCharacter());

		for (int d = 0; d < restDuration.getDotted(); d++) {
			extraGlyphs.append(musicFont.getGlyph("augmentationDot").getCharacter());
		}

		this.glyphs = glyphs.toString();
		this.extraGlyphs = extraGlyphs.isEmpty() ? null : extraGlyphs.toString();

		if (restPosition < -4 || restPosition > 4) {
			ledgerLineGlyphs = switch (restDuration.getDuration()) {
			case WHOLE, HALF ->
				/*
				 * Draw the ledger line as NWC does: just as a "support" for the rest, only if
				 */ /* it is a whole or half rest */ Character.toString(musicFont.getGlyph("legerLine").getCharacter());
			default -> /* don't draw ledger lines for smaller rests */ null;
			};
		} else {
			ledgerLineGlyphs = null;
		}

	}

	@Override
	public void accept(final PositionedMusicalItemVisitor visitor) {
		visitor.visitRestItem(this);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(restPosition + pos, musicFont, zoom));

		if (ledgerLineGlyphs != null) {
			// Draw the ledger line as NWC does: just as a "support" for the rest, only if
			// it is a whole or half rest
			if (restPosition < -4 || restPosition > 4) {
				g2.drawString(ledgerLineGlyphs, posx, posy);
			}
		}

		g2.drawString(glyphs, posx, posy);

		if (extraGlyphs != null) {
			g2.drawString(extraGlyphs,
					(int) (posx + position + EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10 + .5), posy);
		}
	}

	@Override
	public long getDuration() {
		return duration;
	}

	@Override
	public double getPositionX() {
		return position;
	}

	@Override
	public double getPositionY() {
		return restPosition;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public double getWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0 : EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10)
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

	public Duration getRestDuration() {
		return restDuration;
	}

	// layout
	public void setPosition(final double position) {
		this.position = position;
	}

}
