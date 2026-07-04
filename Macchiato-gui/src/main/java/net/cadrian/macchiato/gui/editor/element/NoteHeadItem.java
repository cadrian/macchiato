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
import java.awt.Shape;
import java.awt.font.GlyphVector;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public class NoteHeadItem extends AbstractPositionedMusicalItem {

	public enum StemPosition {
		LEFT, RIGHT;
	}

	private final String glyphs;
	private final String accidentalGlyphs;
	private final StemDirection stemDirection;
	private final StemPosition stemPosition;

	private double accidentalOffset;

	public NoteHeadItem(final ApplicationContext context, final int notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection) {
		super(context, notePosition, noteDuration);

		this.stemDirection = stemDirection;
		this.stemPosition = stemPosition;

		final Glyph noteGlyph;

		final StringBuilder glyphs = new StringBuilder();

		noteGlyph = switch (noteDuration.getDuration()) {
		case WHOLE -> musicFont.getGlyph("noteheadWhole");
		case HALF -> musicFont.getGlyph("noteheadHalf");
		case QUARTER -> musicFont.getGlyph("noteheadHalfFilled");
		case EIGHTH -> musicFont.getGlyph("noteheadHalfFilled");
		case SIXTEENTH -> musicFont.getGlyph("noteheadHalfFilled");
		case THIRTY_SECOND -> musicFont.getGlyph("noteheadHalfFilled");
		case SIXTY_FOURTH -> musicFont.getGlyph("noteheadHalfFilled");
		default -> throw new IllegalStateException("unexpected duration");
		};
		glyphs.append(noteGlyph.getCharacter());

		this.glyphs = glyphs.toString();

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
	}

	@Override
	public void accept(final PositionedMusicalItemVisitor visitor) {
		visitor.visitNoteHeadItem(this);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		g2.setFont(musicFont.getFont(zoom));

		// TODO get rid of int, use double always

		final double posx = x;
		final double posy = y - EditorUtils.getPosition(itemPosition + 4, musicFont, zoom);

		if (itemPosition < -4) {
			for (int pos = -5; pos > itemPosition; pos -= 2) {
				final double posLedgery = y - EditorUtils.getPosition(pos + 3, musicFont, zoom);
				final GlyphVector gvLedger = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
						ledgerLineGlyphs);
				final Shape ledgerShape = gvLedger.getOutline((float) posx, (float) posLedgery);
				g2.fill(ledgerShape);
			}
		} else if (itemPosition > 4) {
			for (int pos = 5; pos < itemPosition; pos += 2) {
				final double posLedgery = y - EditorUtils.getPosition(pos + 5, musicFont, zoom);
				final GlyphVector gvLedger = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
						ledgerLineGlyphs);
				final Shape ledgerShape = gvLedger.getOutline((float) posx, (float) posLedgery);
				g2.fill(ledgerShape);
			}
		}

		if (accidentalGlyphs != null) {
			final GlyphVector gvAccidental = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
					accidentalGlyphs);
			final Shape accidentalShape = gvAccidental.getOutline((float) (posx + position), (float) posy);
			g2.fill(accidentalShape);

			final GlyphVector gvNotehead = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
			final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position + accidentalOffset),
					(float) posy);
			g2.fill(noteHeadShape);
		} else {
			final GlyphVector gvNotehead = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
			final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position), (float) posy);
			g2.fill(noteHeadShape);
		}

		drawExtraGlyphs(g2, posx + EditorUtils.getWidth(glyphs, musicFont, zoom), y, 0, zoom);
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	public StemPosition getStemPosition() {
		return stemPosition;
	}

	@Override
	public double getWidth(final double zoom) {
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0
						: itemDuration.getDotted() * (EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10))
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
		return itemDuration.getDuration() != NoteDuration.WHOLE;
	}

	public Duration getItemDuration() {
		return itemDuration;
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
