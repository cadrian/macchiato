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
package net.cadrian.macchiato.gui.editor;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;

import net.cadrian.macchiato.context.MusicFont;

public final class EditorUtils {

	private EditorUtils() {
		throw new IllegalStateException("no instance");
	}

	public static double getWidth(final String string, final MusicFont musicFont, final double zoom) {
		final AffineTransform affinetransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
		final Font font = musicFont.getFont(zoom);
		return font.getStringBounds(string, frc).getWidth();
	}

	public static double getPosition(final int position, final MusicFont musicFont, final double zoom) {
		final AffineTransform affinetransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
		final Font font = musicFont.getFont(zoom);

		final LineMetrics lineMetrics = font
				.getLineMetrics(Character.toString(musicFont.getGlyph("staff5Lines").getCharacter()), frc);

		// 16 may feel magical... division by 4 because of the 4 intervals between the
		// five staff lines; division by two, again, because the position is for both
		// lines and interlines. There is yet another division by 2 I am not sure of.
		// Maybe because the staff only occupies half the place?
		// Oh, well...
		return position * (lineMetrics.getAscent() / 16);
	}

}
