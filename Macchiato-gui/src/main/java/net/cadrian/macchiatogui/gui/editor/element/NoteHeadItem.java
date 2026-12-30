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

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.ScoreViewContext;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class NoteHeadItem extends AbstractPositionedMusicalItem {

	public enum StemPosition {
		LEFT, RIGHT;
	}

	/** Glyph scale for grace notes (NWC draws them as small notes). */
	public static final double GRACE_SCALE = 0.65;

	private String glyphs;
	private NoteheadShape noteheadShape;
	private boolean blankNotehead;
	private String accidentalGlyphs;
	private Accidental accidental;
	private StemDirection stemDirection;
	private StemPosition stemPosition;
	private final boolean grace;
	private final String noteheadColor;
	private boolean applyNoteheadColor = true;
	private ScoreViewContext viewContext;

	private double accidentalOffset;

	public NoteHeadItem(final MusicFont musicFont, final NoteHeadSpec spec) {
		super(musicFont, spec.notePosition(), spec.noteDuration());

		this.accidental = spec.accidental().accidental();
		this.stemDirection = spec.stemDirection();
		this.stemPosition = spec.stemPosition();
		this.grace = spec.grace() == GraceKind.GRACE;
		this.noteheadColor = spec.noteheadColor();

		this.noteheadShape = spec.noteheadShape() == null ? NoteheadShape.STANDARD : spec.noteheadShape();
		updateGlyph(spec.noteDuration().getDuration());

		updateAccidental(spec.accidental().accidental(), spec.accidental().style() == AccidentalMark.Style.COURTESY);
	}

	private void updateGlyph(final NoteDuration duration) {
		blankNotehead = noteheadShape == NoteheadShape.BLANK;
		final String name = switch (noteheadShape) {
		case X -> switch (duration) {
			case WHOLE -> "noteheadXWhole";
			case HALF -> "noteheadXHalf";
			default -> "noteheadXBlack";
		};
		case HARMONIC -> "noteheadDiamondWhite";
		case DIAMOND -> switch (duration) {
			case WHOLE -> "noteheadDiamondWhole";
			case HALF -> "noteheadDiamondHalf";
			default -> "noteheadDiamondBlack";
		};
		case NON_PITCHED -> switch (duration) {
			case WHOLE -> "noteheadSlashWhiteWhole";
			case HALF -> "noteheadSlashWhiteHalf";
			default -> "noteheadSlashHorizontalEnds";
		};
		case DO -> "noteShapeTriangleUpBlack";
		case RE -> "noteShapeMoonBlack";
		case MI -> "noteShapeDiamondBlack";
		case FA -> "noteShapeTriangleLeftBlack";
		case FA_ALT -> "noteShapeTriangleRightBlack";
		case SO -> "noteShapeRoundBlack";
		case LA -> "noteShapeSquareBlack";
		case TI -> "noteShapeTriangleRoundBlack";
		case BLANK, STANDARD -> switch (duration) {
			case WHOLE -> "noteheadWhole";
			case HALF -> "noteheadHalf";
			default -> "noteheadHalfFilled";
		};
		default -> throw new IllegalStateException("unexpected notehead shape");
		};
		glyphs = Character.toString(musicFont.getGlyph(name).getCharacter());
	}

	public void updateNoteheadShape(final NoteheadShape shape) {
		this.noteheadShape = shape == null ? NoteheadShape.STANDARD : shape;
		updateGlyph(itemDuration.getDuration());
	}

	/**
	 * Updates this notehead's accidental in place, preserving all other notehead
	 * geometry/state. The owning positioned element must invalidate layout before
	 * the next draw.
	 */
	public void updateAccidental(final Accidental accidental, final boolean courtesy) {
		this.accidental = accidental;
		if (accidental == null) {
			accidentalGlyphs = null;
			return;
		}
		final StringBuilder accidentalGlyphs = new StringBuilder();
		final Glyph accidentalGlyph = switch (accidental) {
		case NATURAL -> musicFont.getGlyph("accidentalNatural");
		case SHARP -> musicFont.getGlyph("accidentalSharp");
		case FLAT -> musicFont.getGlyph("accidentalFlat");
		case DOUBLE_SHARP -> musicFont.getGlyph("accidentalDoubleSharp");
		case DOUBLE_FLAT -> musicFont.getGlyph("accidentalDoubleFlat");
		default -> throw new IllegalStateException("unexpected accidental");
		};
		if (courtesy) {
			accidentalGlyphs.append(musicFont.getGlyph("accidentalParensLeft").getCharacter());
			accidentalGlyphs.append(accidentalGlyph.getCharacter());
			accidentalGlyphs.append(musicFont.getGlyph("accidentalParensRight").getCharacter());
		} else {
			accidentalGlyphs.append(accidentalGlyph.getCharacter());
		}
		this.accidentalGlyphs = accidentalGlyphs.toString();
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
		final Color resolvedNoteheadColor = noteheadColor == null ? null
				: (viewContext == null ? ThemeColor.highlight(noteheadColor).getColor()
						: viewContext.resolveElementColor(noteheadColor));
		final boolean colorApplied = applyNoteheadColor && resolvedNoteheadColor != null;
		if (colorApplied) {
			g2.setColor(resolvedNoteheadColor);
		}
		if (!blankNotehead) {
			final GlyphVector gvNotehead = musicFont.getFont(glyphZoom).createGlyphVector(g2.getFontRenderContext(),
					glyphs);
			final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position), (float) posy);
			g2.fill(noteHeadShape);
		}
		if (colorApplied) {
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

	void setApplyNoteheadColor(final boolean applyNoteheadColor) {
		this.applyNoteheadColor = applyNoteheadColor;
	}

	void setViewContext(final ScoreViewContext viewContext) {
		this.viewContext = viewContext;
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
