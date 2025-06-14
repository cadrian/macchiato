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
	private final String extraGlyphs;
	private final String accidentalGlyphs;
	private final String ledgerLineGlyphs;
	private final Duration noteDuration;
	private final int notePosition;
	private final StemDirection stemDirection;

	private double accidentalOffset;
	private double position;

	public NoteHeadItem(final ApplicationContext context, final int notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection) {
		musicFont = context.getMusicFont();
		this.noteDuration = noteDuration;
		this.notePosition = notePosition;
		this.stemDirection = stemDirection;

		final Glyph noteGlyph;

		final StringBuilder glyphs = new StringBuilder();
		final StringBuilder extraGlyphs = new StringBuilder();

		final long num;
		final long den;
		switch (noteDuration.getDotted()) {
		case 0:
			den = noteDuration.getTupletDivisor();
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
			num = 7;
			den = 4;
			break;
		default:
			throw new IllegalStateException("unexpected dotted value");
		}

		noteGlyph = switch (noteDuration.getDuration()) {
		case WHOLE -> {
			duration = MusicalEvent.DURATION_WHOLE * num / den;
			yield musicFont.getGlyph("noteheadWhole");
		}
		case HALF -> {
			duration = MusicalEvent.DURATION_HALF * num / den;
			yield musicFont.getGlyph("noteheadHalf");
		}
		case QUARTER -> {
			duration = MusicalEvent.DURATION_QUARTER * num / den;
			yield musicFont.getGlyph("noteheadHalfFilled");
		}
		case EIGHTH -> {
			duration = MusicalEvent.DURATION_EIGHTH * num / den;
			yield musicFont.getGlyph("noteheadHalfFilled");
		}
		case SIXTEENTH -> {
			duration = MusicalEvent.DURATION_SIXTEENTH * num / den;
			yield musicFont.getGlyph("noteheadHalfFilled");
		}
		case THIRTY_SECOND -> {
			duration = MusicalEvent.DURATION_THIRTY_SECOND * num / den;
			yield musicFont.getGlyph("noteheadHalfFilled");
		}
		case SIXTY_FOURTH -> {
			duration = MusicalEvent.DURATION_SIXTY_FOURTH * num / den;
			yield musicFont.getGlyph("noteheadHalfFilled");
		}
		default -> throw new IllegalStateException("unexpected duration");
		};
		glyphs.append(noteGlyph.getCharacter());

		for (int d = 0; d < noteDuration.getDotted(); d++) {
			extraGlyphs.append(musicFont.getGlyph("augmentationDot").getCharacter());
		}

		this.glyphs = glyphs.toString();
		this.extraGlyphs = extraGlyphs.isEmpty() ? null : extraGlyphs.toString();

		if (accidental == null) {
			accidentalGlyphs = null;
		} else {
			final StringBuilder accidentalGlyphs = new StringBuilder();
			final Glyph accidentalGlyph = switch (accidental) {
			case NATURAL -> musicFont.getGlyph("accidentalNatural");
			case SHARP -> musicFont.getGlyph("accidentalSharp");
			case FLAT -> musicFont.getGlyph("accidentalFlat");
			case DOUBLE_SHARP -> musicFont.getGlyph("accidentalDoubleSharp");
			case DOUBLE_FLAT -> musicFont.getGlyph("accidentalDoubleFlat");
			default -> throw new IllegalStateException("unexpected accidental");
			};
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
		return notePosition;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	@Override
	public double getWidth(final double zoom) {
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0 : EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10)
				+ EditorUtils.getDurationWidth(duration, zoom);
	}

	@Override
	public double getStemPositionX(final double zoom) {
		// TODO will change with chords, when stems can be on the other side
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public double getNotePositionX(final double zoom) {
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

	public boolean hasAccidental() {
		return accidentalGlyphs != null;
	}

	public double getAccidentalWidth(final double zoom) {
		return EditorUtils.getWidth(accidentalGlyphs, musicFont, zoom);
	}

	public void setAccidentalOffset(final double accidentalOffset) {
		this.accidentalOffset = accidentalOffset;
	}

	public double getAccidentalOffset() {
		return accidentalOffset;
	}

}
