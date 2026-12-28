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
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;

public class TempoVarianceElement extends AbstractTimelessMusicalElement {

	private final TempoVariance modelVariance;
	private final MusicFont musicFont;
	private final String label;
	private String glyph;
	private final float pos;
	private final TextJustify justify;

	public TempoVarianceElement(final long startTime, final ApplicationContext context,
			final TempoVariance variance) {
		super(startTime, variance.getColor(), variance.getVisibility(), variance.isWide());
		modelVariance = variance;
		musicFont = context.getMusicFont();
		label = variance.getStyle().getShortLabel();
		pos = variance.getPosition(0);
		justify = variance.getJustify();
		if (variance.getStyle() == TempoVarianceStyle.BREATH_MARK) {
			glyph = "breathMarkComma";
		} else if (variance.getStyle() == TempoVarianceStyle.CAESURA) {
			glyph = "caesura";
		} else if (variance.getStyle() == TempoVarianceStyle.FERMATA) {
			glyph = pos < 0 ? "fermataBelow" : "fermataAbove";
		}
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode && !isVisible()) {
			return;
		}
		final boolean anchorMode = !viewerMode && !isWide();
		final int anchorX = (int) (x + .5);
		final double baseX = anchorMode ? x + getAnchorWidth(zoom) : x;
		final double dy = EditorUtils.getPosition(pos, musicFont, zoom);
		final int posy = (int) (y + .5 - dy);
		g2.setColor(getColor());
		if (glyph != null) {
			final Font glyphFont = musicFont.getFont(zoom / 1.6);
			final GlyphVector gv = glyphFont.createGlyphVector(g2.getFontRenderContext(),
					Character.toString(musicFont.getGlyph(glyph).getCharacter()));
			final double width = gv.getLogicalBounds().getWidth();
			g2.drawGlyphVector(gv, (float) (baseX + (justify == TextJustify.CENTER ? -width / 2
					: justify == TextJustify.RIGHT ? -width : 0)), posy);
		} else {
			final Font textFont = getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom);
			final FontRenderContext frc = g2.getFontRenderContext();
			final double width = textFont.getStringBounds(label, frc).getWidth();
			final double textX = baseX + (justify == TextJustify.CENTER ? -width / 2
					: justify == TextJustify.RIGHT ? -width : 0);
			g2.setFont(textFont);
			g2.drawString(label, (float) (textX + .5), posy);
		}
		if (anchorMode) {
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
		if (glyph != null) {
			return EditorUtils.getWidth(Character.toString(musicFont.getGlyph(glyph).getCharacter()), musicFont,
					zoom / 1.6);
		}
		final Font textFont = getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		return textFont.getStringBounds(label, frc).getWidth();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTempoVarianceElement(this);
	}

	@Override
	public TempoVariance getModelElement() {
		return modelVariance;
	}

	@Override
	public String toString() {
		return "TempoVarianceElement [style=" + modelVariance.getStyle() + ", " + super.toString() + "]";
	}

}
