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
package net.cadrian.macchiatogui.nwc.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Fonts {

	private final Map<String, Font> fonts = new LinkedHashMap<>();

	Fonts() {
		for (final FontStyle style : FontStyle.values()) {
			final Font font = new Font(style.getKey());
			font.applyDefaults(style);
			fonts.put(style.getKey(), font);
		}
	}

	public void copyFrom(final Fonts source) {
		fonts.clear();
		for (final Map.Entry<String, Font> entry : source.fonts.entrySet()) {
			final Font copy = new Font(entry.getKey());
			copy.copyFrom(entry.getValue());
			fonts.put(entry.getKey(), copy);
		}
		for (final FontStyle style : FontStyle.values()) {
			if (!fonts.containsKey(style.getKey())) {
				final Font font = new Font(style.getKey());
				font.applyDefaults(style);
				fonts.put(style.getKey(), font);
			}
		}
	}

	public Font getFont(final String name) {
		return fonts.computeIfAbsent(name, n -> {
			final Font font = new Font(n);
			final FontStyle style = FontStyle.of(n);
			if (style != null) {
				font.applyDefaults(style);
			}
			return font;
		});
	}

	public Font getFont(final FontStyle style) {
		return getFont(style.getKey());
	}

	public Map<String, Font> getFonts() {
		return Collections.unmodifiableMap(fonts);
	}

}
