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
import net.cadrian.macchiato.gui.editor.MusicalElement;
import net.cadrian.macchiato.nwc.model.Note;

public class NoteElement implements MusicalElement {

	private final Note note;
	private final MusicFont musicFont;
	private final String glyphs;

	public NoteElement(final ApplicationContext context, final Note note) {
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
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, double remainingWidth, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(note.getPosition() + 4, musicFont, zoom));
		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

}
