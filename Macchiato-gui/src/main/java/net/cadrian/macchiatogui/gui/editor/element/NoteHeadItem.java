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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class NoteHeadItem extends AbstractPositionedMusicalItem {

	public enum StemPosition {
		LEFT, RIGHT;
	}

	/** Glyph scale for grace notes (NWC draws them as small notes). */
	public static final double GRACE_SCALE = 0.65;

	private final String glyphs;
	private final String accidentalGlyphs;
	private final Accidental accidental;
	private StemDirection stemDirection;
	private StemPosition stemPosition;
	private final boolean grace;
	private final String noteheadColor;

	private double accidentalOffset;

	public NoteHeadItem(final ApplicationContext context, final float notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection) {
		this(context, notePosition, noteDuration, accidental, isCourtesyAccidental, stemPosition, stemDirection, false);
	}

	public NoteHeadItem(final ApplicationContext context, final float notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection, final boolean grace) {
		this(context, notePosition, noteDuration, accidental, isCourtesyAccidental, stemPosition, stemDirection, grace,
				null);
	}

	public NoteHeadItem(final ApplicationContext context, final float notePosition, final Duration noteDuration,
			final Accidental accidental, final boolean isCourtesyAccidental, final StemPosition stemPosition,
			final StemDirection stemDirection, final boolean grace, final String noteheadColor) {
		super(context, notePosition, noteDuration);

		this.accidental = accidental;
		this.stemDirection = stemDirection;
		this.stemPosition = stemPosition;
		this.grace = grace;
		this.noteheadColor = noteheadColor;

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
		final double glyphZoom = glyphZoom(zoom);
		g2.setFont(musicFont.getFont(glyphZoom));

		// TODO get rid of int, use double always

		final double posx = x;
		final double posy = y - EditorUtils.getPosition(itemPosition + 4, musicFont, zoom);

		if (accidentalGlyphs != null) {
			final GlyphVector gvAccidental = musicFont.getFont(glyphZoom).createGlyphVector(g2.getFontRenderContext(),
					accidentalGlyphs);
			final Shape accidentalShape = gvAccidental.getOutline((float) (posx + accidentalOffset), (float) posy);
			g2.fill(accidentalShape);
		}

		final Color previousColor = g2.getColor();
		if (noteheadColor != null) {
			g2.setColor(ThemeColor.highlight(noteheadColor).getColor());
		}
		final GlyphVector gvNotehead = musicFont.getFont(glyphZoom).createGlyphVector(g2.getFontRenderContext(),
				glyphs);
		final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position), (float) posy);
		g2.fill(noteHeadShape);
		if (noteheadColor != null) {
			g2.setColor(previousColor);
		}

		drawExtraGlyphs(g2, posx + EditorUtils.getWidth(glyphs, musicFont, glyphZoom), y, 0, glyphZoom);
	}

	public boolean isGrace() {
		return grace;
	}

	/**
	 * Zoom for the glyph rendering/width computations: grace notes are scaled down.
	 */
	private double glyphZoom(final double zoom) {
		return grace ? zoom * GRACE_SCALE : zoom;
	}

	@Override
	public StemDirection getStemDirection() {
		return stemDirection;
	}

	public void setStemDirection(final StemDirection stemDirection) {
		this.stemDirection = stemDirection;
	}

	public Accidental getAccidental() {
		return accidental;
	}

	public StemPosition getStemPosition() {
		return stemPosition;
	}

	public void setStemPosition(final StemPosition stemPosition) {
		this.stemPosition = stemPosition;
	}

	@Override
	public double getWidth(final double zoom) {
		final double glyphZoom = glyphZoom(zoom);
		return position + EditorUtils.getWidth(glyphs, musicFont, glyphZoom)
				+ (extraGlyphs == null ? 0
						: itemDuration.getDotted()
								* (EditorUtils.getWidth(extraGlyphs, musicFont, glyphZoom) + glyphZoom / 10))
				+ EditorUtils.getDurationWidth(duration, glyphZoom);
	}

	@Override
	public double getStemPositionX(final double zoom) {
		return position + EditorUtils.getWidth(glyphs, musicFont, glyphZoom(zoom));
	}

	@Override
	public double getNotePositionX(final double zoom) {
		return position;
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
		return EditorUtils.getWidth(accidentalGlyphs, musicFont, glyphZoom(zoom));
	}

	/** Width of the notehead glyph alone (no accidental, no dots), at this zoom. */
	public double getNoteheadWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, glyphZoom(zoom));
	}

	/**
	 * Black-head column width ({@code noteheadHalfFilled}) at this zoom. Seconds
	 * and layered alignment use this even when the chord is all wholes.
	 */
	public double getReferenceNoteheadWidth(final double zoom) {
		return EditorUtils.getWidth(Character.toString(musicFont.getGlyph("noteheadHalfFilled").getCharacter()),
				musicFont, glyphZoom(zoom));
	}

	public void setAccidentalOffset(final double accidentalOffset) {
		this.accidentalOffset = accidentalOffset;
	}

	public double getAccidentalOffset() {
		return accidentalOffset;
	}

}
