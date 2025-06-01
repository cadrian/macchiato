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
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.LineMetrics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.BarElement;
import net.cadrian.macchiato.nwc.model.Note;

public class BarNote implements BarElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(BarNote.class);

	private final ApplicationContext context;
	private final Note note;
	private final MusicFont musicFont;
	private final double preferredWidth;
	private final String glyphs;

	public BarNote(final ApplicationContext context, final Note note) {
		this.context = context;
		this.note = note;
		musicFont = context.getMusicFont();

		final Glyph noteGlyph;

		final StringBuilder glyphs = new StringBuilder();

		// add ledger lines
		final int pos = note.getPosition();
		if (pos < 0) {
			for (int i = -1; i >= pos; i--) {
				glyphs.append(musicFont.getGlyph("staffPosLower" + -i).getCharacter());
			}
		} else if (pos > 0) {
			for (int i = 1; i <= pos; i++) {
				glyphs.append(musicFont.getGlyph("staffPosRaise" + i).getCharacter());
			}
		}

		final String stemDirection;
		switch (note.getStemDirection()) {
		case UP:
			stemDirection = "Up";
			break;
		case DOWN:
			stemDirection = "Down";
			break;
		case AUTO:
			if (note.getPosition() < 0) {
				stemDirection = "Up";
			} else {
				stemDirection = "Down";
			}
			break;
		default:
			// unreachable
			throw new IllegalStateException("invalid stem direction");
		}

		switch (note.getDuration().getDuration()) {
		case WHOLE:
			noteGlyph = musicFont.getGlyph("metNoteWhole");
			break;
		case HALF:
			noteGlyph = musicFont.getGlyph("metNoteHalf" + stemDirection);
			break;
		case QUARTER:
			noteGlyph = musicFont.getGlyph("metNoteQuarter" + stemDirection);
			break;
		case EIGHTH:
			noteGlyph = musicFont.getGlyph("metNote8th" + stemDirection);
			break;
		case SIXTEENTH:
			noteGlyph = musicFont.getGlyph("metNote16th" + stemDirection);
			break;
		case THIRTY_SECOND:
			noteGlyph = musicFont.getGlyph("metNote32rd" + stemDirection);
			break;
		case SIXTY_FOURTH:
			noteGlyph = musicFont.getGlyph("metNote64th" + stemDirection);
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(noteGlyph.getCharacter());
		this.glyphs = glyphs.toString();

		preferredWidth = noteGlyph.getWidth();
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
		final int posy = (int) (y + .5 - (note.getPosition() + 4) * (lineMetrics.getAscent() / 16));

		LOGGER.debug("note: ({},{})", posx, posy);
		g2.drawString(glyphs, posx, posy);
	}

}
