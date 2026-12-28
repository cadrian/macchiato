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

import java.util.ArrayList;
import java.util.List;

/**
 * Splits an NWC lyric line into sung syllables. Hyphens separate syllables
 * within a word; whitespace separates words/syllables; a standalone
 * underscore consumes one note without displaying a syllable.
 */
public final class LyricTokenizer {

	private LyricTokenizer() {
		// utility class
	}

	public static List<LyricToken> tokenize(final String line) {
		final List<LyricToken> result = new ArrayList<>();
		if (line == null || line.isEmpty()) {
			return result;
		}
		final StringBuilder current = new StringBuilder();
		int i = 0;
		while (i < line.length()) {
			final char c = line.charAt(i++);
			if (Character.isWhitespace(c)) {
				flush(result, current, false, true);
			} else if (c == '-') {
				flush(result, current, true, false);
			} else {
				current.append(c);
			}
		}
		flush(result, current, false, false);
		return result;
	}

	private static void flush(final List<LyricToken> result, final StringBuilder current, final boolean hyphenAfter,
			final boolean spaceAfter) {
		if (current.isEmpty()) {
			return;
		}
		final String text = current.toString();
		current.setLength(0);
		if ("_".equals(text)) {
			result.add(new LyricToken("", false, spaceAfter, true));
		} else {
			result.add(new LyricToken(text, hyphenAfter, spaceAfter, false));
		}
	}

}
