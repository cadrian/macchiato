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
import java.awt.geom.Path2D;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.Note;

public class NoteElement extends AbstractTimedMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(NoteElement.class);

	private final Note note;
	private final MusicFont musicFont;
	private final String glyphs;
	private BeamGroup beamGroup;
	private final String accidentalGlyphs;
	private int accidentalOffset;

	public NoteElement(final long startTime, final ApplicationContext context, final Note note) {
		super(startTime);

		this.note = note;
		musicFont = context.getMusicFont();

		final Glyph noteGlyph;

		final StringBuilder glyphs = new StringBuilder();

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

		final Duration noteDuration = note.getDuration();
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
			setDuration(DURATION_WHOLE * num / den);
			noteGlyph = musicFont.getGlyph("metNoteWhole");
			break;
		case HALF:
			setDuration(DURATION_HALF * num / den);
			noteGlyph = musicFont.getGlyph("metNoteHalf" + stemDirection);
			break;
		case QUARTER:
			setDuration(DURATION_QUARTER * num / den);
			noteGlyph = musicFont.getGlyph("metNoteQuarter" + stemDirection);
			break;
		case EIGHTH:
			setDuration(DURATION_EIGHTH * num / den);
			noteGlyph = musicFont.getGlyph("metNote8th" + stemDirection);
			break;
		case SIXTEENTH:
			setDuration(DURATION_SIXTEENTH * num / den);
			noteGlyph = musicFont.getGlyph("metNote16th" + stemDirection);
			break;
		case THIRTY_SECOND:
			setDuration(DURATION_THIRTY_SECOND * num / den);
			noteGlyph = musicFont.getGlyph("metNote32rd" + stemDirection);
			break;
		case SIXTY_FOURTH:
			setDuration(DURATION_SIXTY_FOURTH * num / den);
			noteGlyph = musicFont.getGlyph("metNote64th" + stemDirection);
			break;
		default:
			throw new IllegalStateException("unexpected duration");
		}
		glyphs.append(noteGlyph.getCharacter());
		if (noteDuration.isDotted()) {
			glyphs.append(musicFont.getGlyph("augmentationDot").getCharacter());
		}
		this.glyphs = glyphs.toString();

		final Accidental accidental = note.getAccidental();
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
			if (note.isCourtesyAccidental()) {
				accidentalGlyphs.append(musicFont.getGlyph("accidentalParensLeft").getCharacter());
				accidentalGlyphs.append(accidentalGlyph.getCharacter());
				accidentalGlyphs.append(musicFont.getGlyph("accidentalParensRight").getCharacter());
			} else {
				accidentalGlyphs.append(accidentalGlyph.getCharacter());
			}
			this.accidentalGlyphs = accidentalGlyphs.toString();
		}
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitNoteElement(this);
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom) + zoom / 10 + getAccidentalWidth(zoom);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double remainingWidth,
			final double zoom) {
		g2.setFont(musicFont.getFont(zoom));
		final int notePosition = note.getPosition();
		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5 - EditorUtils.getPosition(notePosition + 4, musicFont, zoom));

		if (notePosition < -4) {
			for (int pos = -5; pos > notePosition; pos -= 2) {
				final int posLedgery = (int) (y + .5 - EditorUtils.getPosition(pos + 3, musicFont, zoom));
				g2.drawString(Character.toString(musicFont.getGlyph("legerLine").getCharacter()), posx, posLedgery);
			}
		} else if (notePosition > 4) {
			for (int pos = 5; pos < notePosition; pos += 2) {
				final int posLedgery = (int) (y + .5 - EditorUtils.getPosition(pos + 5, musicFont, zoom));
				g2.drawString(Character.toString(musicFont.getGlyph("legerLine").getCharacter()), posx, posLedgery);
			}
		}

		if (accidentalGlyphs != null) {
			g2.drawString(accidentalGlyphs, posx, posy);
			g2.drawString(glyphs, posx + (int) getAccidentalWidth(zoom), posy);
		} else {
			g2.drawString(glyphs, posx, posy);
		}

		final Font defaultFont = Font.decode(null);
		g2.setFont(defaultFont);
		g2.setColor(Color.red);
		g2.drawString(Long.toString(getStartTime()), posx,
				(int) (y + .5 - EditorUtils.getPosition(notePosition + 6, musicFont, zoom)));
	}

	public void drawBeam(final Graphics2D g, final double x1, final double y1, // stem 1 top
			final double x2, final double y2, // stem 2 top
			final double beamThickness) {

		// Bottom points of the beam (shift down by thickness)
		final double y1b = y1 + beamThickness;
		final double y2b = y2 + beamThickness;

		final Path2D.Double beam = new Path2D.Double();
		beam.moveTo(x1, y1); // top left
		beam.lineTo(x2, y2); // top right
		beam.lineTo(x2, y2b); // bottom right
		beam.lineTo(x1, y1b); // bottom left
		beam.closePath();

		g.fill(beam);
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	public BeamGroup createBeamGroup() {
		beamGroup = new BeamGroup();
		beamGroup.addNote(this);
		return beamGroup;
	}

	public void addToBeamGroup(final BeamGroup beamGroup) {
		this.beamGroup = beamGroup;
		beamGroup.addNote(this);
	}

	private double getAccidentalWidth(final double zoom) {
		return accidentalGlyphs == null ? 0 : EditorUtils.getWidth(accidentalGlyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public int getAccidentalOffset() {
		return accidentalOffset;
	}

	@Override
	public void setAccidentalOffset(final int accidentalPosition) {
		accidentalOffset = accidentalPosition;
	}

	@Override
	public String toString() {
		return "NoteElement [note=" + note + ", musicFont=" + musicFont + ", glyphs=" + glyphs + ", beamGroup="
				+ beamGroup + ", accidentalGlyphs=" + accidentalGlyphs + ", accidentalOffset=" + accidentalOffset
				+ ", toString()=" + super.toString() + "]";
	}

}
