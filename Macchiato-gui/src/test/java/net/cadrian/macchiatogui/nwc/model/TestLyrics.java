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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class TestLyrics {

	@Test
	public void tokenizesHyphensWhitespaceSkipsAndUnicode() {
		final List<LyricToken> tokens = LyricTokenizer.tokenize("Sou-ve-nez-vous _ l'ou-bli-ez cœur,");
		assertEquals(9, tokens.size());
		assertEquals(new LyricToken("Sou", true, false, false), tokens.get(0));
		assertEquals(new LyricToken("ve", true, false, false), tokens.get(1));
		assertEquals(new LyricToken("nez", true, false, false), tokens.get(2));
		assertEquals(new LyricToken("vous", false, true, false), tokens.get(3));
		assertEquals(new LyricToken("", false, true, true), tokens.get(4));
		assertEquals(new LyricToken("l'ou", true, false, false), tokens.get(5));
		assertEquals(new LyricToken("bli", true, false, false), tokens.get(6));
		assertEquals(new LyricToken("ez", false, true, false), tokens.get(7));
		assertEquals(new LyricToken("cœur,", false, false, false), tokens.get(8));
	}

	@Test
	public void copiesAndTracksLineCount() {
		final Lyrics lyrics = new Lyrics();
		lyrics.setPlacement(LyricsPlacement.TOP);
		lyrics.setAlignment(LyricsAlignment.START);
		lyrics.setOffset(-3);
		lyrics.setLineCount(2);
		lyrics.setLyrics(0, "one");
		lyrics.setLyrics(1, "two");
		final Lyrics copy = lyrics.copy();
		assertEquals(LyricsPlacement.TOP, copy.getPlacement());
		assertEquals(LyricsAlignment.START, copy.getAlignment());
		assertEquals(-3, copy.getOffset());
		assertEquals(2, copy.getLyricsCount());
		assertEquals("one", copy.getLyrics(0));
		assertEquals("two", copy.getLyrics(1));
		lyrics.setLineCount(1);
		assertEquals(1, lyrics.getLineCount());
		assertFalse(copy.getLineCount() == 1);
		assertTrue(copy.getLyricsCount() == 2);
	}

}
