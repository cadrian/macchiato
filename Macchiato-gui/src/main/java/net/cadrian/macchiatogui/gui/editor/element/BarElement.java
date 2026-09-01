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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;

public class BarElement extends AbstractTimelessMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(BarElement.class);

	private final MusicFont musicFont;

	private final String glyphs;

	public BarElement(final long startTime, final ApplicationContext context, final Bar bar) {
		super(startTime, bar.getColor(), bar.getVisibility(), bar.isWide());

		musicFont = context.getMusicFont();

		glyphs = getGlyphs(bar.getStyle(), musicFont).toString();
	}

	public static String getGlyphs(final BarStyle barStyle, final MusicFont musicFont) {
		final Glyph barGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("style={}", barStyle);
		barGlyph = switch (barStyle) {
		case SINGLE -> musicFont.getGlyph("barlineSingle");
		case DOUBLE -> musicFont.getGlyph("barlineDouble");
		case BROKEN_SINGLE -> musicFont.getGlyph("barlineDashed");
		case BROKEN_DOUBLE -> /* Does not exist in SMuFL? Using dotted instead */ musicFont.getGlyph("barlineDotted");
		case MASTER_REPEAT_OPEN -> musicFont.getGlyph("repeatLeft");
		case MASTER_REPEAT_CLOSE -> musicFont.getGlyph("repeatRight");
		case LOCAL_REPEAT_OPEN -> musicFont.getGlyph("leftRepeatSmall");
		case LOCAL_REPEAT_CLOSE -> musicFont.getGlyph("rightRepeatSmall");
		case SECTION_OPEN -> musicFont.getGlyph("barlineReverseFinal");
		case SECTION_CLOSE -> musicFont.getGlyph("barlineFinal");
		case TRANSPARENT -> null;
		default -> throw new IllegalStateException("unexpected bar style");
		};
		if (barGlyph != null) {
			glyphs.append(barGlyph.getCharacter());
		}
		return glyphs.toString();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitBarElement(this);
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		return viewerMode && !isVisible() ? 0 : EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode && !isVisible()) {
			return;
		}

		final Color color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5);
		g2.setFont(musicFont.getFont(zoom));
		g2.drawString(glyphs, posx, posy);
	}

	@Override
	public String toString() {
		return "BarElement [musicFont=" + musicFont + ", glyphs=" + glyphs + ", toString()=" + super.toString() + "]";
	}

}
