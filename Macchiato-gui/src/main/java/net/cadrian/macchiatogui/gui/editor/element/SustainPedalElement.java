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
import java.awt.font.GlyphVector;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;

public class SustainPedalElement extends AbstractTimelessMusicalElement {

	public static final String PEDAL_DOWN = "\uE650";
	public static final String PEDAL_UP = "\uE655";

	private static final double SCALE = 0.8;

	private final MusicFont musicFont;
	private final String glyphs;
	private final float pos;
	private final SustainPedal modelPedal;

	public SustainPedalElement(final long startTime, final ApplicationContext context, final SustainPedal sustain) {
		super(startTime, sustain.getColor(), sustain.getVisibility(), sustain.isWide());

		modelPedal = sustain;
		musicFont = context.getMusicFont();

		glyphs = switch (sustain.getStatus()) {
		case Down -> PEDAL_DOWN;
		case Released -> PEDAL_UP;
		default -> throw new IllegalStateException("Unsupported dynamic value");
		};

		pos = sustain.getPosition(0);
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

		final Font musicFont = this.musicFont.getFont(zoom * SCALE);
		final GlyphVector gv = musicFont.createGlyphVector(g2.getFontRenderContext(), glyphs);
		g2.drawGlyphVector(gv, posx, posy);

		if (!viewerMode && !isWide()) {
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

		return EditorUtils.getWidth(glyphs, musicFont, zoom * SCALE);
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitSustainPedalElement(this);
	}

	public SustainPedal getModelPedal() {
		return modelPedal;
	}

	@Override
	public SustainPedal getModelElement() {
		return modelPedal;
	}

}
