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

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Tempo;

public class TempoElement extends AbstractTimelessMusicalElement {

	private final MusicFont musicFont;
	private final String glyphs;
	private final String tempo;
	private final boolean wide;
	private final int pos;

	public TempoElement(final long startTime, final ApplicationContext context, final Tempo tempo) {
		super(startTime, tempo.getColor(), tempo.getVisibility());

		musicFont = context.getMusicFont();
		this.tempo = Integer.toString(tempo.getTempo());
		wide = tempo.isWide();
		pos = tempo.getPosition(0);

		final StringBuilder glyphs = new StringBuilder();
		glyphs.append(switch (tempo.getBase().getDuration()) {
		case WHOLE -> musicFont.getGlyph("noteWhole").getCharacter();
		case HALF -> musicFont.getGlyph("noteHalfUp").getCharacter();
		case QUARTER -> musicFont.getGlyph("noteQuarterUp").getCharacter();
		case EIGHTH -> musicFont.getGlyph("noteEighthUp").getCharacter();
		case SIXTEENTH -> musicFont.getGlyph("noteSixteenthUp").getCharacter();
		case THIRTY_SECOND -> musicFont.getGlyph("noteThirtySecondUp").getCharacter();
		case SIXTY_FOURTH -> musicFont.getGlyph("noteSixtyFourthUp").getCharacter();
		default -> throw new IllegalStateException("Unsupported beat value");
		});

		switch (tempo.getBase().getDotted()) {
		case 1:
			glyphs.append(Character.toString(musicFont.getGlyph("augmentationDot").getCharacter()));
			break;
		case 2:
			glyphs.append(Character.toString(musicFont.getGlyph("augmentationDot").getCharacter()));
			glyphs.append(Character.toString(musicFont.getGlyph("augmentationDot").getCharacter()));
			break;
		}

		this.glyphs = glyphs.toString();
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom,
			final ScoreDrawContext sdc) {
		final int posx = (int) (x + .5);
		final double dy = EditorUtils.getPosition(pos, musicFont, zoom);
		final int posy = (int) (y + .5 - dy);

		// ---- Note

		final Font musicFont = getMusicFont(zoom / 2.0);

		final GlyphVector gv = musicFont.createGlyphVector(g2.getFontRenderContext(), glyphs);
		g2.drawGlyphVector(gv, posx, posy);

		final Rectangle2D noteBounds = gv.getVisualBounds();
		final int glyphWidth = (int) noteBounds.getWidth();

		// ---- Text

		final Font textFont = getTextFont(zoom / 3.0);
		g2.setFont(textFont);

		// Vertical alignment
		final FontMetrics textMetrics = g2.getFontMetrics(textFont);
		final double noteMidY = posy + noteBounds.getY() + noteBounds.getHeight() / 2.0;
		final int textBaselineY = (int) (noteMidY + textMetrics.getAscent() * 2.0 / 3.0);

		g2.drawString(" = " + tempo, posx + glyphWidth, textBaselineY);
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		if (!wide) {
			return 0;
		}

		return getElementWidth(zoom);
	}

	public double getElementWidth(final double zoom) {
		final double glyphSize = EditorUtils.getWidth(glyphs, musicFont, zoom / 2.0);

		final Font textFont = getTextFont(zoom / 3.0);
		final AffineTransform affinetransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
		final double textSize = textFont.getStringBounds(" = " + tempo, frc).getWidth();

		return glyphSize + textSize;
	}

	private Font getMusicFont(final double zoom) {
		return musicFont.getFont(zoom);
	}

	private Font getTextFont(final double zoom) {
		return new Font(Font.SANS_SERIF, Font.PLAIN, 2).deriveFont((float) zoom);
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTempoElement(this);
	}

	@Override
	public String toString() {
		return "TempoElement [glyphs=" + glyphs + ", tempo=" + tempo + ", wide=" + wide + ", toString()="
				+ super.toString() + "]";
	}

}
