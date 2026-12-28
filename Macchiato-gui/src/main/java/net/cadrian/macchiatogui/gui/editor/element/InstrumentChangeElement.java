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

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;

public class InstrumentChangeElement extends AbstractTimelessMusicalElement {

	private final InstrumentChange modelElement;
	private final MusicFont musicFont;
	private final String label;
	private final float pos;

	public InstrumentChangeElement(final long startTime, final ApplicationContext context,
			final InstrumentChange instrumentChange) {
		super(startTime, instrumentChange.getColor(), instrumentChange.getVisibility(), instrumentChange.isWide());
		modelElement = instrumentChange;
		musicFont = context.getMusicFont();
		final String name = instrumentChange.getInstrument().getName();
		label = name == null || name.isBlank() ? "Instrument Change" : name;
		pos = instrumentChange.getPosition(0);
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
		final Font textFont = getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom);
		g2.setFont(textFont);
		g2.drawString(label, posx, posy);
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
		final Font textFont = getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom);
		final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
		return textFont.getStringBounds(label, frc).getWidth();
	}

	public String getLabel() {
		return label;
	}

	@Override
	public InstrumentChange getModelElement() {
		return modelElement;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitInstrumentChangeElement(this);
	}

}
