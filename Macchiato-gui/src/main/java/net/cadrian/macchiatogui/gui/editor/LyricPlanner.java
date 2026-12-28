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

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiatogui.gui.editor.element.LyricSyllable;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.LyricToken;
import net.cadrian.macchiatogui.nwc.model.LyricTokenizer;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Assigns lyric syllables to the staff elements that can carry them.
 */
final class LyricPlanner {

	private LyricPlanner() {
		// utility class
	}

	static Map<VisibleElement, List<LyricSyllable>> plan(final Staff staff) {
		final Map<VisibleElement, List<LyricSyllable>> result = new IdentityHashMap<>();
		final Lyrics lyrics = staff.getLyrics();
		final int lineCount = lyrics.getLyricsCount();
		if (lineCount <= 0) {
			return result;
		}

		final List<VisibleElement> candidates = new ArrayList<>();
		SoundingElement previousSounding = null;
		final int ne = staff.getElementsCount();
		for (int i = 0; i < ne; i++) {
			final VisibleElement element = staff.getElement(i);
			if (element instanceof final SoundingElement sounding) {
				if (isAttached(sounding, previousSounding)) {
					candidates.add(sounding);
				}
				previousSounding = sounding;
			} else if (element instanceof final Rest rest) {
				if (rest.getLyricSyllableMode() == LyricSyllableMode.ALWAYS) {
					candidates.add(rest);
				}
				previousSounding = null;
			}
		}

		for (int line = 0; line < lineCount; line++) {
			final String text = lyrics.getLyrics(line);
			if (text == null || text.isBlank()) {
				continue;
			}
			final List<LyricToken> tokens = LyricTokenizer.tokenize(text);
			final int count = Math.min(candidates.size(), tokens.size());
			for (int i = 0; i < count; i++) {
				final LyricToken token = tokens.get(i);
				final VisibleElement candidate = candidates.get(i);
				result.computeIfAbsent(candidate, k -> new ArrayList<>())
						.add(new LyricSyllable(line, token.text(), token.hyphenAfter(), token.spaceAfter(), token.skip()));
			}
		}
		return result;
	}

	private static boolean isAttached(final SoundingElement sounding, final SoundingElement previousSounding) {
		final LyricSyllableMode mode = sounding.getLyricSyllableMode();
		if (mode == LyricSyllableMode.NEVER) {
			return false;
		}
		if (mode == LyricSyllableMode.ALWAYS) {
			return true;
		}
		if (sounding.isGrace()) {
			return false;
		}
		if (previousSounding != null && (previousSounding.isSlur() || previousSounding.isTie() || previousSounding.hasAnyTie())) {
			return false;
		}
		return true;
	}

}
