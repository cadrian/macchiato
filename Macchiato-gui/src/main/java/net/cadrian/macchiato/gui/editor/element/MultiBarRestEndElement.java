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
package net.cadrian.macchiato.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MeasureElement;
import net.cadrian.macchiato.nwc.model.MultiRestEndBar;

public class MultiBarRestEndElement implements MeasureElement {

	private final MusicFont musicFont;
	private final String rightGlyphs;

	public MultiBarRestEndElement(final ApplicationContext context, final MultiRestEndBar multiRestEndBar) {
		musicFont = context.getMusicFont();
		rightGlyphs = Character.toString(musicFont.getGlyph("restHBarRight").getCharacter());
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		return EditorUtils.getWidth(rightGlyphs, musicFont, zoom) + zoom / 10;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, double remainingWidth, final double zoom) {
		// nothing, handled by MultiBarRestStartElement
	}

	@Override
	public double getGlyphWidth(final double zoom) {
		return EditorUtils.getWidth(rightGlyphs, musicFont, zoom);
	}

}
