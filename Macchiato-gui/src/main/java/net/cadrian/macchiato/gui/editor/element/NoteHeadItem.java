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
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public class NoteHeadItem implements PositionedMusicalItem {

	public enum StemPosition {
		LEFT, RIGHT;
	}

	private final long duration;

	private final MusicFont musicFont;
	private final String glyphs;
	private final String accidentalGlyphs;
	private final String ledgerLineGlyphs;
	private final Duration noteDuration;
	private final int notePosition;
	private final StemDirection stemDirection;

	private StemPosition stemPosition;
	private double accidentalOffset;
	private double position;

	public NoteHeadItem(final ApplicationContext context, final int notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection) {
		musicFont = context.getMusicFont();
		this.noteDuration = noteDuration;
		this.notePosition = notePosition;
		this.stemPosition = stemPosition;
		this.stemDirection = stemDirection;

		final Glyph noteGlyph;

		final StringBuilder glyphs = new StringBuilder();

		final long num;
		final long den;
		if (noteDuration.isDotted()) {
			num = 3;
			den = 2;
		} else {
			den = noteDuration.getTupletDivisor();
			if (den == 1) {
				num = 1;
			} else {
				num = Long.highestOneBit(den - 1);
			}
		}

		switch (noteDuration.getDuration()) {
		case WHOLE:
			duration = MusicalEvent.DURATION_WHOLE * num / den;
			noteGlyph = musicFont.getGlyph("noteheadWhole");
			break;
		case HALF:
			duration = MusicalEvent.DURATION_HALF * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalf");
			break;
		case QUARTER:
			duration = MusicalEvent.DURATION_QUARTER * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalfFilled");
			break;
		case EIGHTH:
			duration = MusicalEvent.DURATION_EIGHTH * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalfFilled");
			break;
		case SIXTEENTH:
			duration = MusicalEvent.DURATION_SIXTEENTH * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalfFilled");
			break;
		case THIRTY_SECOND:
			duration = MusicalEvent.DURATION_THIRTY_SECOND * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalfFilled");
			break;
		case SIXTY_FOURTH:
			duration = MusicalEvent.DURATION_SIXTY_FOURTH * num / den;
			noteGlyph = musicFont.getGlyph("noteheadHalfFilled");
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(noteGlyph.getCharacter());
		if (noteDuration.isDotted()) {
			glyphs.append(musicFont.getGlyph("augmentationDot").getCharacter());
		}
		this.glyphs = glyphs.toString();

		if (accidental == null) {
			accidentalGlyphs = null;
		} else {
			final StringBuilder accidentalGlyphs = new StringBuilder();
			final Glyph accidentalGlyph;
			switch (accidental) {
			case NATURAL:
				accidentalGlyph = musicFont.getGlyph("accidentalNatural");
				break;
			case SHARP:
				accidentalGlyph = musicFont.getGlyph("accidentalSharp");
				break;
			case FLAT:
				accidentalGlyph = musicFont.getGlyph("accidentalFlat");
				break;
			case DOUBLE_SHARP:
				accidentalGlyph = musicFont.getGlyph("accidentalDoubleSharp");
				break;
			case DOUBLE_FLAT:
				accidentalGlyph = musicFont.getGlyph("accidentalDoubleFlat");
				break;
			default:
				throw new IllegalStateException("unexpected accidental");
			}
			if (isCourtesyAccidental) {
				accidentalGlyphs.append(musicFont.getGlyph("accidentalParensLeft").getCharacter());
				accidentalGlyphs.append(accidentalGlyph.getCharacter());
				accidentalGlyphs.append(musicFont.getGlyph("accidentalParensRight").getCharacter());
			} else {
				accidentalGlyphs.append(accidentalGlyph.getCharacter());
			}
			this.accidentalGlyphs = accidentalGlyphs.toString();
		}

		if (notePosition < -4 || notePosition > 4) {
			ledgerLineGlyphs = Character.toString(musicFont.getGlyph("legerLine").getCharacter());
		} else {
			ledgerLineGlyphs = null;
		}
	}

	@Override
	public void accept(final PositionedMusicalItemVisitor visitor) {
		visitor.visitNoteHeadItem(this);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));

		// TODO get rid of int, use double always

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(notePosition + 4, musicFont, zoom));

		if (notePosition < -4) {
			for (int pos = -5; pos > notePosition; pos -= 2) {
				final int posLedgery = (int) (y + .5 - EditorUtils.getPosition(pos + 3, musicFont, zoom));
				g2.drawString(ledgerLineGlyphs, posx, posLedgery);
			}
		} else if (notePosition > 4) {
			for (int pos = 5; pos < notePosition; pos += 2) {
				final int posLedgery = (int) (y + .5 - EditorUtils.getPosition(pos + 5, musicFont, zoom));
				g2.drawString(ledgerLineGlyphs, posx, posLedgery);
			}
		}

		if (accidentalGlyphs != null) {
			g2.drawString(accidentalGlyphs, (int) (posx + position + .5), posy);
			g2.drawString(glyphs, (int) (posx + position + accidentalOffset + .5), posy);
		} else {
			g2.drawString(glyphs, (int) (posx + position + .5), posy);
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
		return notePosition;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public double getWidth(final double zoom) {
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public double getStemPositionX(double zoom) {
		// TODO will change with chords, when stems can be on the other side
		return getWidth(zoom);
	}

	@Override
	public double getNotePositionX(double zoom) {
		return accidentalOffset;
	}

	@Override
	public boolean hasStem() {
		return noteDuration.getDuration() != NoteDuration.WHOLE;
	}

	public Duration getNoteDuration() {
		return noteDuration;
	}

	// layout
	public void setPosition(final double position) {
		this.position = position;
	}

	public void setStemPosition(final StemPosition stemPosition) {
		this.stemPosition = stemPosition;
	}

	public boolean hasAccidental() {
		return accidentalGlyphs != null;
	}

	public double getAccidentalWidth(double zoom) {
		return EditorUtils.getWidth(accidentalGlyphs, musicFont, zoom);
	}

	public void setAccidentalOffset(double accidentalOffset) {
		this.accidentalOffset = accidentalOffset;
	}

	public double getAccidentalOffset() {
		return accidentalOffset;
	}

}
