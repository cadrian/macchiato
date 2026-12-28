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
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.FontStyle;

public class DynamicElement extends AbstractTimelessMusicalElement {

	public static final boolean NWC_COMPAT;
	static {
		NWC_COMPAT = true;
	}

	private final Dynamic dynamic;
	private final MusicFont musicFont;
	private final String glyphs;
	private final float pos;
	private final boolean defaultVelocity;
	private final int velocity;

	public DynamicElement(final long startTime, final ApplicationContext context, final Dynamic dynamic) {
		super(startTime, dynamic.getColor(), dynamic.getVisibility(), dynamic.isWide());

		this.dynamic = dynamic;
		musicFont = context.getMusicFont();
		defaultVelocity = dynamic.isDefaultVelocity();
		velocity = dynamic.getVelocity();

		glyphs = switch (dynamic.getStyle()) {
		case ppp -> "\uE52A";
		case pp -> "\uE529";
		case p -> "\uE520";
		case mp -> "\uE52C";
		case mf -> "\uE52D";
		case f -> "\uE522";
		case ff -> "\uE52E";
		case fff -> "\uE52F";
		default -> throw new IllegalStateException("Unsupported dynamic value");
		};

		pos = dynamic.getPosition(0);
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

		final Font musicFont = this.musicFont.getFont(zoom);
		final GlyphVector gv = musicFont.createGlyphVector(g2.getFontRenderContext(), glyphs);
		g2.drawGlyphVector(gv, posx, posy);

		if (!viewerMode && !defaultVelocity) {
			g2.setColor(invisibleColor());
			g2.setFont(getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom));
			g2.drawString(" [" + velocity + "]", (int) (posx + gv.getLogicalBounds().getWidth() + .5), posy);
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

		final double glyphSize = EditorUtils.getWidth(glyphs, musicFont, zoom);

		if (NWC_COMPAT) {
			// NWC never counts the text size in its width
			return glyphSize;
		}

		// Don't know if it's a good idea, keeping the code for later reference
		final double textSize;
		if (!viewerMode && !defaultVelocity) {
			final Font textFont = getConfiguredTextFont(FontStyle.STAFF_ITALIC.getKey(), 1.0, zoom);
			final AffineTransform affinetransform = new AffineTransform();
			final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);

			textSize = textFont.getStringBounds(" [" + velocity + "]", frc).getWidth();
		} else {
			textSize = 0;
		}

		return glyphSize + textSize;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitDynamicElement(this);
	}

	@Override
	public Dynamic getModelElement() {
		return dynamic;
	}

}
