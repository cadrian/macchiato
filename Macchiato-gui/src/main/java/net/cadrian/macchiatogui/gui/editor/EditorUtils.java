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
package net.cadrian.macchiatogui.gui.editor;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.MusicFont;

public final class EditorUtils {

	private static final Logger LOGGER = LoggerFactory.getLogger(EditorUtils.class);

	private static final Map<MusicFont, Map<Double, Double>> PixelsPerStaffSpace = new ConcurrentHashMap<>();

	private EditorUtils() {
		throw new IllegalStateException("no instance");
	}

	public static double getDurationWidth(final long duration, final double zoom) {
		final double dur = Math.sqrt(duration);
		return Math.max(zoom / 10, dur * zoom / 100);
	}

	public static double getWidth(final String string, final MusicFont musicFont, final double zoom) {
		final AffineTransform affinetransform = new AffineTransform();
		final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
		final Font font = musicFont.getFont(zoom);
		return font.getStringBounds(string, frc).getWidth();
	}

	public static double getPixelsPerStaffSpace(final MusicFont musicFont, final double zoom) {
		return PixelsPerStaffSpace.computeIfAbsent(musicFont, m -> new ConcurrentHashMap<>()).computeIfAbsent(zoom,
				z -> {
					final double staffSpace = musicFont.getEngravingDefault("staffSpace", 4.0);

					LOGGER.debug("staffSpace={}", staffSpace);

					final AffineTransform affinetransform = new AffineTransform();
					final FontRenderContext frc = new FontRenderContext(affinetransform, true, true);
					final Font font = musicFont.getFont(zoom);

					final LineMetrics lineMetrics = font
							.getLineMetrics(Character.toString(musicFont.getGlyph("staff5Lines").getCharacter()), frc);

					return staffSpace * lineMetrics.getAscent() / 32;
				});
	}

	public static double getPosition(final double position, final MusicFont musicFont, final double zoom) {
		return position * getPixelsPerStaffSpace(musicFont, zoom) / 2;
	}

	public static String getGlyphsNumber(final int number, final String glyphPrefix, final MusicFont musicFont) {
		final StringBuilder result = new StringBuilder();
		for (final char c : Integer.toString(number).toCharArray()) {
			result.append(musicFont.getGlyph(glyphPrefix + c).getCharacter());
		}
		return result.toString();
	}

}
