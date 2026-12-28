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
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.Tempo;

public class TempoElement extends AbstractTimelessMusicalElement {

	private final Tempo modelTempo;
	private final MusicFont musicFont;
	private final String glyphs;
	private final String tempo;
	private final float pos;
	private final String text;

	public TempoElement(final long startTime, final ApplicationContext context, final Tempo tempo) {
		super(startTime, tempo.getColor(), tempo.getVisibility(), tempo.isWide());

		modelTempo = tempo;
		musicFont = context.getMusicFont();
		this.tempo = Integer.toString(tempo.getTempo());
		text = tempo.getText();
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
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode && !isVisible()) {
			return;
		}

		final boolean anchorMode = !viewerMode && !isWide();
		final int anchorX = (int) (x + .5);
		final int posx = anchorMode ? (int) (x + getAnchorWidth(zoom) + .5) : anchorX;
		final double dy = EditorUtils.getPosition(pos, musicFont, zoom);
		final int posy = (int) (y + .5 - dy);

		g2.setColor(getColor());

		final Font textFont = getConfiguredTextFont(FontStyle.STAFF_BOLD.getKey(), 1.0, zoom);

		// Prepare note glyph
		final Font musicFont = this.musicFont.getFont(zoom / 2.5);
		final GlyphVector gv = musicFont.createGlyphVector(g2.getFontRenderContext(), glyphs);
		final Rectangle2D noteBounds = gv.getVisualBounds();
		final int glyphWidth = (int) noteBounds.getWidth();

		// Vertical alignment
		final FontMetrics textMetrics = g2.getFontMetrics(textFont);
		final double noteMidY = posy + noteBounds.getY() + noteBounds.getHeight() / 2.0;
		final int textBaselineY = (int) (noteMidY + textMetrics.getAscent() / 2.0);

		g2.setFont(textFont);

		if (text != null) {
			final String head = text + " (";
			g2.drawString(head, posx, textBaselineY);
			final Rectangle2D sb = textMetrics.getStringBounds(head, g2);
			g2.drawGlyphVector(gv, (int) (posx + sb.getWidth() + .5), posy);
			g2.drawString(" = " + tempo + ")", (int) (posx + sb.getWidth() + .5 + glyphWidth), textBaselineY);
		} else {
			g2.drawGlyphVector(gv, posx, posy);
			g2.drawString(" = " + tempo, posx + glyphWidth, textBaselineY);
		}

		if (!viewerMode && !isWide()) {
			g2.setColor(getColor());
			drawAnchor(g2, anchorX, posy, zoom);
		}
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (viewerMode && !isVisible()) {
			return 0;
		}
		if (!isWide()) {
			return viewerMode ? 0 : getAnchorWidth(zoom);
		}

		final double glyphSize = EditorUtils.getWidth(glyphs, musicFont, zoom / 2.5);

		final Font textFont = getConfiguredTextFont(FontStyle.STAFF_BOLD.getKey(), 1.0, zoom);
		final AffineTransform affinetransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
		final double textSize;

		if (text != null) {
			textSize = textFont.getStringBounds(text + " ( = " + tempo + ")", frc).getWidth();
		} else {
			textSize = textFont.getStringBounds(" = " + tempo, frc).getWidth();
		}

		return glyphSize + textSize;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTempoElement(this);
	}

	@Override
	public Tempo getModelElement() {
		return modelTempo;
	}

	@Override
	public String toString() {
		return "TempoElement [glyphs=" + glyphs + ", tempo=" + tempo + ", toString()=" + super.toString() + "]";
	}

}
