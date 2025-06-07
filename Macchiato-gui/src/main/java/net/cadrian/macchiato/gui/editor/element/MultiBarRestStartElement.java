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
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.nwc.model.MultiRestBar;
import net.cadrian.macchiato.nwc.model.TimeSignature;

public class MultiBarRestStartElement extends AbstractTimedMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(MultiBarRestStartElement.class);

	private final MusicFont musicFont;
	private final String leftGlyphs;
	private final String middleGlyphs;
	private final String countGlyphs;
	private final MultiBarRestEndElement endElement;

	public MultiBarRestStartElement(final long startTime, final ApplicationContext context,
			final TimeSignature timeSignature, final MultiRestBar multiRestBar) {
		super(startTime);

		final int count = multiRestBar.getBarCount();
		musicFont = context.getMusicFont();

		final long barDuration;
		switch (timeSignature.getSig()) {
		case COMMON_TIME:
			barDuration = 4 * MusicalEvent.DURATION_QUARTER;
			break;
		case ALLA_BREVE:
			barDuration = 2 * MusicalEvent.DURATION_HALF;
			break;
		case STANDARD:
			final long dur;
			switch (timeSignature.getBeatValue()) {
			case WHOLE:
				dur = MusicalEvent.DURATION_WHOLE;
				break;
			case HALF:
				dur = MusicalEvent.DURATION_HALF;
				break;
			case QUARTER:
				dur = MusicalEvent.DURATION_QUARTER;
				break;
			case EIGHTH:
				dur = MusicalEvent.DURATION_EIGHTH;
				break;
			case SIXTEENTH:
				dur = MusicalEvent.DURATION_SIXTEENTH;
				break;
			case THIRTY_SECOND:
				dur = MusicalEvent.DURATION_THIRTY_SECOND;
				break;
			case SIXTY_FOURTH:
				dur = MusicalEvent.DURATION_SIXTY_FOURTH;
				break;
			default:
				throw new IllegalStateException("unexpected beat value");
			}
			barDuration = timeSignature.getBeats() * dur;
			break;
		default:
			throw new IllegalStateException("unexpected time signature");
		}
		final long duration = barDuration * multiRestBar.getBarCount();

		final long endTime = startTime + duration;
		endElement = new MultiBarRestEndElement(endTime, context);
		setDuration(duration);

		// TODO "restHBar" if count==1 ? (don't think so)

		final StringBuilder countGlyphs = new StringBuilder();
		for (final char c : Integer.toString(count).toCharArray()) {
			countGlyphs.append(musicFont.getGlyph("timeSig" + c).getCharacter());
		}
		this.countGlyphs = countGlyphs.toString();

		leftGlyphs = Character.toString(musicFont.getGlyph("restHBarLeft").getCharacter());
		middleGlyphs = Character.toString(musicFont.getGlyph("restHBarMiddle").getCharacter());
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitMultiBarRestStartElement(this);
	}

	public MultiBarRestEndElement getEndElement() {
		return endElement;
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(leftGlyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double remainingWidth,
			final double zoom) {
		g2.setFont(musicFont.getFont(zoom));

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(4, musicFont, zoom));

		final double lw = EditorUtils.getWidth(leftGlyphs, musicFont, zoom);
		final double mw = EditorUtils.getWidth(middleGlyphs, musicFont, zoom) - 1;
		final double rw = EditorUtils.getWidth(endElement.rightGlyphs, musicFont, zoom);

		final double width = endElement.getPosition() + endElement.getPreferredWidth(zoom) - getPosition();

		final int xmin = posx + (int) (zoom / 10);
		final int xmax = posx + (int) (width - zoom / 10 - rw);

		int midx = (int) (xmin + lw) - 1;
		g2.drawString(middleGlyphs, midx, posy);
		while (midx < xmax - mw) {
			midx += mw;
			g2.drawString(middleGlyphs, midx, posy);
		}
		int midx2 = (int) (xmax + 1 - mw);
		g2.drawString(middleGlyphs, midx2, posy);
		while (midx2 >= midx) {
			midx2 -= mw;
			g2.drawString(middleGlyphs, midx2, posy);
		}

		g2.drawString(leftGlyphs, xmin, posy);
		g2.drawString(endElement.rightGlyphs, xmax - 1, posy);

		// centered count

		final double cw = EditorUtils.getWidth(countGlyphs, musicFont, zoom);
		final int cx = posx + (int) ((width - cw) / 2);
		final int cy = (int) (y + .5 - EditorUtils.getPosition(11, musicFont, zoom));
		g2.drawString(countGlyphs, cx, cy);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(leftGlyphs, musicFont, zoom);
	}

	@Override
	public String toString() {
		return "MultiBarRestStartElement [musicFont=" + musicFont + ", leftGlyphs=" + leftGlyphs + ", middleGlyphs="
				+ middleGlyphs + ", countGlyphs=" + countGlyphs + ", endElement=" + endElement + ", toString()="
				+ super.toString() + "]";
	}

}
