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

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.KeySignature;

public class TestKeySignatureElement {

	private static KeySignature flats(final char... letters) {
		final KeySignature k = new KeySignature();
		for (final char c : letters) {
			k.setB(c == 'b' ? Accidental.FLAT : k.getB());
			k.setE(c == 'e' ? Accidental.FLAT : k.getE());
			k.setA(c == 'a' ? Accidental.FLAT : k.getA());
			k.setD(c == 'd' ? Accidental.FLAT : k.getD());
			k.setG(c == 'g' ? Accidental.FLAT : k.getG());
			k.setC(c == 'c' ? Accidental.FLAT : k.getC());
			k.setF(c == 'f' ? Accidental.FLAT : k.getF());
		}
		return k;
	}

	private static KeySignature sharps(final char... letters) {
		final KeySignature k = new KeySignature();
		for (final char c : letters) {
			k.setB(c == 'b' ? Accidental.SHARP : k.getB());
			k.setE(c == 'e' ? Accidental.SHARP : k.getE());
			k.setA(c == 'a' ? Accidental.SHARP : k.getA());
			k.setD(c == 'd' ? Accidental.SHARP : k.getD());
			k.setG(c == 'g' ? Accidental.SHARP : k.getG());
			k.setC(c == 'c' ? Accidental.SHARP : k.getC());
			k.setF(c == 'f' ? Accidental.SHARP : k.getF());
		}
		return k;
	}

	// --- Happy: bar 41 (C min → Bb maj) ---
	@Test
	public void testCMinorToBFlatMajor_cancelsOnlyAFlat() {
		final KeySignature prev = flats('b', 'e', 'a');
		final KeySignature curr = flats('b', 'e');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(3, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 3);
		assertGlyph(glyphs.get(1), Accidental.FLAT, 4);
		assertGlyph(glyphs.get(2), Accidental.FLAT, 7);
	}

	@Test
	public void testBFlatMajorToCMinor_noCancelsAddsAFlat() {
		final KeySignature prev = flats('b', 'e');
		final KeySignature curr = flats('b', 'e', 'a');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(3, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.FLAT, 4);
		assertGlyph(glyphs.get(1), Accidental.FLAT, 7);
		assertGlyph(glyphs.get(2), Accidental.FLAT, 3);
	}

	@Test
	public void testFirstKey_noCancels() {
		final KeySignature curr = flats('b', 'e', 'a');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, null,
				null);
		Assert.assertEquals(3, glyphs.size());
		for (final KeySignatureElement.SignatureGlyph sg : glyphs) {
			Assert.assertEquals(Accidental.FLAT, sg.accidental);
		}
	}

	@Test
	public void testCMinorToCMajor_cancelsThreeFlats() {
		final KeySignature prev = flats('b', 'e', 'a');
		final KeySignature curr = new KeySignature();
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(3, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 4);
		assertGlyph(glyphs.get(1), Accidental.NATURAL, 7);
		assertGlyph(glyphs.get(2), Accidental.NATURAL, 3);
	}

	@Test
	public void testGMajorToCMajor_cancelsFSharp() {
		final KeySignature prev = sharps('f');
		final KeySignature curr = new KeySignature();
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(1, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 8);
	}

	@Test
	public void testFMajorToGMajor_cancelFlatThenSharp() {
		final KeySignature prev = flats('b');
		final KeySignature curr = sharps('f');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(2, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 4);
		assertGlyph(glyphs.get(1), Accidental.SHARP, 8);
	}

	@Test
	public void testSameKeyRestated_noCancels() {
		final KeySignature prev = flats('b', 'e', 'a');
		final KeySignature curr = flats('b', 'e', 'a');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(3, glyphs.size());
		for (final KeySignatureElement.SignatureGlyph sg : glyphs) {
			Assert.assertEquals(Accidental.FLAT, sg.accidental);
		}
	}

	@Test
	public void testBassClef_cancelUsesBassPositions() {
		final KeySignature prev = flats('b', 'e', 'a');
		final KeySignature curr = flats('b', 'e');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				ClefType.BASS);
		Assert.assertEquals(3, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 1);
		assertGlyph(glyphs.get(1), Accidental.FLAT, 2);
		assertGlyph(glyphs.get(2), Accidental.FLAT, 5);
	}

	@Test
	public void testNullClef_defaultsTreble() {
		final KeySignature prev = flats('b', 'e', 'a');
		final KeySignature curr = flats('b', 'e');
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, prev,
				null);
		Assert.assertEquals(3, glyphs.size());
		assertGlyph(glyphs.get(0), Accidental.NATURAL, 3);
		assertGlyph(glyphs.get(1), Accidental.FLAT, 4);
		assertGlyph(glyphs.get(2), Accidental.FLAT, 7);
	}

	@Test
	public void testCMajorFirstKey_noGlyphs() {
		final KeySignature curr = new KeySignature();
		final List<KeySignatureElement.SignatureGlyph> glyphs = KeySignatureElement.computeSignatureGlyphs(curr, null,
				null);
		Assert.assertTrue(glyphs.isEmpty());
	}

	private static void assertGlyph(final KeySignatureElement.SignatureGlyph sg, final Accidental expectedAccidental,
			final int expectedPos) {
		Assert.assertEquals(expectedAccidental, sg.accidental);
		Assert.assertEquals(expectedPos, sg.pos);
	}

}
