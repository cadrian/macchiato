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
package net.cadrian.macchiatogui.context;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Font;

import org.junit.Test;

public class TestMusicFont {

	@Test
	public void notationTypefaceActuallySwitchesMusicFont() {
		final MusicFont musicFont = new MusicFont();
		final Font bravura = musicFont.getFont(35.0);
		assertTrue(musicFont.setTypeface("Bravura Text"));
		final Font bravuraText = musicFont.getFont(35.0);
		assertNotEquals(bravura.getName(), bravuraText.getName());
		assertEquals("Bravura Text", musicFont.getTypeface());
		assertTrue(musicFont.setTypeface("Bravura"));
		assertEquals("Bravura", musicFont.getTypeface());
		assertFalse(musicFont.setTypeface("Bravura"));
		assertFalse(musicFont.setTypeface("Linux Libertine O"));
		assertEquals("Bravura", musicFont.getTypeface());
	}

}
