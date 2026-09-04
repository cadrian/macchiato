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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestSlurTieParsing {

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

	private static SoundingElement element(final Score score, final int index) {
		final Staff staff = score.getStaff(0);
		int sounding = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final SoundingElement element) {
				if (sounding == index) {
					return element;
				}
				sounding++;
			}
		}
		throw new IllegalStateException("not enough sounding elements");
	}

	@Test
	public void testDurSlur() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:8th,Slur|Pos:0",
				"|Note|Dur:8th|Pos:0");
		final Note slurred = (Note) element(score, 0);
		assertTrue(slurred.isSlur());
		assertFalse(element(score, 1).isSlur());
	}

	@Test
	public void testOptsSlur() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:8th|Pos:0|Opts:Slur=Auto",
				"|Note|Dur:8th|Pos:0");
		assertTrue(element(score, 0).isSlur());
	}

	@Test
	public void testPerPitchTie() throws IOException {
		final Score score = parse("|AddStaff|Name:\"T\"", "|Clef|Type:Treble", "|Note|Dur:8th|Pos:0^",
				"|Note|Dur:8th|Pos:0");
		assertTrue(element(score, 0).isTie(0));
		assertFalse(element(score, 1).isTie(0));
	}

}
