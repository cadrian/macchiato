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
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestAccidentalParsing {

	private static Score parse(final String... content) throws IOException {
		final Path file = Files.createTempFile("macchiato-test", ".nwctxt");
		final StringBuilder text = new StringBuilder("!NoteWorthyComposer(2.751)\n");
		for (final String line : content) {
			text.append(line).append('\n');
		}
		text.append("!NoteWorthyComposer-End\n");
		Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8));
		return new NwcModelBuilder(file.toString()).read();
	}

	@Test
	public void testDoubleAndCourtesyAccidentals() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble",
				"|Note|Dur:4th|Pos:x0", "|Note|Dur:4th|Pos:v0)", "|Chord|Dur:4th|Pos:x0,v2");
		final Staff staff = score.getStaff(0);
		final Note sharp = (Note) staff.getElement(1);
		assertEquals(Accidental.DOUBLE_SHARP, sharp.getAccidental(0));
		final Note flat = (Note) staff.getElement(2);
		assertEquals(Accidental.DOUBLE_FLAT, flat.getAccidental(0));
		assertTrue(flat.isCourtesyAccidental(0));
		final Chord chord = (Chord) staff.getElement(3);
		assertEquals(Accidental.DOUBLE_SHARP, chord.getAccidental(0));
		assertEquals(Accidental.DOUBLE_FLAT, chord.getAccidental(1));
		assertFalse(chord.isCourtesyAccidental(1));
	}

}
