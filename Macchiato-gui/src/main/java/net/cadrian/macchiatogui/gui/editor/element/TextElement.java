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
import java.awt.geom.AffineTransform;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;

public class TextElement extends AbstractTimelessMusicalElement {

	private final Text modelText;
	private final MusicFont musicFont;
	private final String value;
	private final String fontKey;
	private final float scale;
	private final TextJustify justify;
	private final float pos;

	public TextElement(final long startTime, final MusicFont musicFont, final Text text) {
		super(startTime, ElementStyle.of(text));
		modelText = text;
		this.musicFont = musicFont;
		value = text.getText();
		fontKey = text.getFont();
		scale = text.getScale() / 100f;
		justify = text.getJustify();
		pos = text.getPosition(0);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode)) {
			return;
		}
		final boolean anchorMode = !viewerMode && !isWide();
		final int anchorX = (int) (x + .5);
		final double baseX = anchorMode ? x + getAnchorWidth(zoom) : x;
		final Font textFont = getConfiguredTextFont(fontKey, scale, zoom);
		final FontRenderContext frc = g2.getFontRenderContext();
		final double width = textFont.getStringBounds(value, frc).getWidth();
		double textX = baseX;
		if (justify == TextJustify.CENTER) {
			textX = baseX - width / 2.0;
		} else if (justify == TextJustify.RIGHT) {
			textX = baseX - width;
		}
		final double dy = EditorUtils.getPosition(pos, musicFont, zoom);
		final int posy = (int) (y + .5 - dy);
		g2.setColor(getColor());
		g2.setFont(textFont);
		g2.drawString(value, (float) (textX + .5), posy);
		if (anchorMode) {
			g2.setColor(getColor());
			drawAnchor(g2, anchorX, posy, zoom);
		}
	}

	@Override
	public double[] getVerticalDrawExtent(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return new double[] { 0, 0 };
		}
		final double baseline = -EditorUtils.getPosition(pos, musicFont, zoom);
		final Font font = getConfiguredTextFont(fontKey, scale, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		final double ascent = font.getLineMetrics(value.isEmpty() ? "M" : value, frc).getAscent();
		final double descent = font.getLineMetrics(value.isEmpty() ? "M" : value, frc).getDescent();
		return new double[] { baseline - ascent, baseline + descent };
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (!isVisible(viewerMode)) {
			return 0;
		}
		if (!isWide()) {
			return viewerMode ? 0 : getAnchorWidth(zoom);
		}
		final Font textFont = getConfiguredTextFont(fontKey, scale, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		return textFont.getStringBounds(value, frc).getWidth();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitTextElement(this);
	}

	@Override
	public Text getModelElement() {
		return modelText;
	}

	@Override
	public String toString() {
		return "TextElement [value=" + value + ", font=" + fontKey + ", " + super.toString() + "]";
	}

	@Override
	protected boolean usesExpressionAnchor() {
		return true;
	}

}
