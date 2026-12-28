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

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;

public class TimeSignatureElement extends AbstractTimelessMusicalElement {

	private final TimeSignature timeSignature;
	private final MusicFont musicFont;
	private final String glyphs;
	private final String numGlyphs;
	private final String denGlyphs;

	public TimeSignatureElement(final long startTime, final ApplicationContext context,
			final TimeSignature timeSignature) {
		super(startTime, timeSignature.getColor(), timeSignature.getVisibility(), timeSignature.isWide());

		this.timeSignature = timeSignature;
		musicFont = context.getMusicFont();

		switch (timeSignature.getSig()) {
		case COMMON_TIME:
			numGlyphs = denGlyphs = null;
			final Glyph ctGlyph = musicFont.getGlyph("timeSigCommon");
			glyphs = Character.toString(ctGlyph.getCharacter());
			break;
		case ALLA_BREVE:
			numGlyphs = denGlyphs = null;
			final Glyph abGlyph = musicFont.getGlyph("timeSigCutCommon");
			glyphs = Character.toString(abGlyph.getCharacter());
			break;
		case STANDARD:
			numGlyphs = EditorUtils.getGlyphsNumber(timeSignature.getBeats(), "timeSig", musicFont);

			switch (timeSignature.getBeatValue()) {
			case WHOLE:
				denGlyphs = EditorUtils.getGlyphsNumber(1, "timeSig", musicFont);
				break;
			case HALF:
				denGlyphs = EditorUtils.getGlyphsNumber(2, "timeSig", musicFont);
				break;
			case QUARTER:
				denGlyphs = EditorUtils.getGlyphsNumber(4, "timeSig", musicFont);
				break;
			case EIGHTH:
				denGlyphs = EditorUtils.getGlyphsNumber(8, "timeSig", musicFont);
				break;
			case SIXTEENTH:
				denGlyphs = EditorUtils.getGlyphsNumber(16, "timeSig", musicFont);
				break;
			case THIRTY_SECOND:
				denGlyphs = EditorUtils.getGlyphsNumber(32, "timeSig", musicFont);
				break;
			case SIXTY_FOURTH:
				denGlyphs = EditorUtils.getGlyphsNumber(64, "timeSig", musicFont);
				break;
			default:
				throw new IllegalStateException("Unsupported beat value");
			}

			glyphs = null;
			break;
		default:
			throw new IllegalStateException("Illegal time signature");
		}
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTimeSignatureElement(this);
	}

	@Override
	public TimeSignature getModelElement() {
		return timeSignature;
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (viewerMode && !isVisible()) {
			return 0;
		}

		if (glyphs != null) {
			return EditorUtils.getWidth(glyphs, musicFont, zoom);
		}
		final double num = EditorUtils.getWidth(numGlyphs, musicFont, zoom);
		final double den = EditorUtils.getWidth(denGlyphs, musicFont, zoom);
		return Math.max(num, den);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode && !isVisible()) {
			return;
		}

		g2.setFont(musicFont.getFont(zoom));

		final Color color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}

		if (glyphs != null) {
			final int posx = (int) (x + .5);
			final int posy = (int) (y + .5 - EditorUtils.getPosition(4, musicFont, zoom));
			g2.drawString(glyphs, posx, posy);
		} else {
			final int numposx = (int) (x + .5);
			final int numposy = (int) (y + .5 - EditorUtils.getPosition(6, musicFont, zoom));
			g2.drawString(numGlyphs, numposx, numposy);

			final int denposx = (int) (x + .5);
			final int denposy = (int) (y + .5 - EditorUtils.getPosition(2, musicFont, zoom));
			g2.drawString(denGlyphs, denposx, denposy);
		}
	}

	@Override
	public String toString() {
		return "TimeSignatureElement [musicFont=" + musicFont + ", glyphs=" + glyphs + ", numGlyphs=" + numGlyphs
				+ ", denGlyphs=" + denGlyphs + ", toString()=" + super.toString() + "]";
	}

}
