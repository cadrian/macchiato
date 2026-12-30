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

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.ScoreViewContext;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.DurationTiming;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

abstract class AbstractPositionedMusicalItem implements PositionedMusicalItem {

	protected final long duration;
	protected final MusicFont musicFont;
	protected final String extraGlyphs; // dots
	protected final Duration itemDuration;
	protected final float itemPosition;

	protected double position;

	ScoreViewContext viewContext;

	void setViewContext(final ScoreViewContext viewContext) {
		this.viewContext = viewContext;
	}

	protected boolean isDurationPadding() {
		return viewContext == null || viewContext.getPageSetup() == null || viewContext.getPageSetup().isDurationPadding();
	}

	protected AbstractPositionedMusicalItem(final MusicFont musicFont, final float itemPosition,
			final Duration itemDuration) {
		this.musicFont = musicFont;
		this.itemDuration = itemDuration;
		this.itemPosition = itemPosition;

		duration = DurationTiming.ticks(itemDuration);

		switch (itemDuration.getDotted()) {
		case 0 -> extraGlyphs = null;
		case 1, 2 -> extraGlyphs = Character.toString(musicFont.getGlyph("augmentationDot").getCharacter());
		default -> throw new IllegalStateException("unexpected dot value");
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
		return itemPosition;
	}

	protected void drawExtraGlyphs(final Graphics2D g2, final double x, final double y, final int pos,
			final double zoom) {
		if (extraGlyphs != null) {
			final double extraposx0 = x + position + zoom / 10;
			final double extraw = EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 20;
			for (int d = 0; d < itemDuration.getDotted(); d++) {
				final double extraposx = extraposx0 + extraw * d;
				final double extraposy = y - EditorUtils.getPosition(itemPosition + pos + 5, musicFont, zoom);
				final GlyphVector gvExtra = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
						extraGlyphs);
				final Shape extraShape = gvExtra.getOutline((float) extraposx, (float) extraposy);
				g2.fill(extraShape);
			}
		}
	}

}
