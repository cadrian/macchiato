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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.MgzScoreReader;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreWriter;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestEndingParsing {

	private static Score parse(final String content) throws IOException {
		final Path file = Files.createTempFile("macchiato-test", ".nwctxt");
		final StringBuilder text = new StringBuilder("!NoteWorthyComposer(2.751)\n");
		text.append("|AddStaff|Name:\"T\"\n");
		text.append("|Clef|Type:Treble\n");
		text.append(content).append('\n');
		text.append("!NoteWorthyComposer-End\n");
		Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8));
		return new NwcModelBuilder(file.toString()).read();
	}

	private static Ending ending(final Score score) {
		final Staff staff = score.getStaff(0);
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final Ending ending) {
				return ending;
			}
		}
		throw new AssertionError("no ending element");
	}

	@Test
	public void testSingleEnding() throws IOException {
		final Ending ending = ending(parse("|Ending|Endings:1"));
		assertEquals(List.of("1"), ending.getEndings());
		assertNull(ending.getText());
		assertTrue(ending.isNwcCompat());
	}

	@Test
	public void testDefaultDcEnding() throws IOException {
		final Ending ending = ending(parse("|Ending|Endings:1,D"));
		assertEquals(List.of("1", "D"), ending.getEndings());
		assertNull(ending.getText());
		assertTrue(ending.isNwcCompat());
	}

	@Test
	public void testClosedBracket() throws IOException {
		final Ending ending = ending(parse("|Ending|Endings:1|ClosedBracket:Y"));
		assertTrue(ending.isClosedBracket());
	}

	@Test
	public void testEndingMgzRoundTrip() throws IOException {
		final Score score = parse("|Ending|Endings:2");
		final Ending ending = ending(score);
		ending.setText("fin");
		ending.setClosedBracket(true);
		ending.setBracketHeight(7);
		ending.setVerticalOffset(2);

		final Path file = Files.createTempFile("macchiato-test", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, null, null), file);
			final Ending reloaded = ending(new MgzScoreReader().read(file).score());
			assertEquals(List.of("2"), reloaded.getEndings());
			assertEquals("fin", reloaded.getText());
			assertTrue(reloaded.isNwcCompat());
			assertTrue(reloaded.isClosedBracket());
			assertEquals(7, reloaded.getBracketHeight());
			assertEquals(2, reloaded.getVerticalOffset());
		} finally {
			Files.deleteIfExists(file);
		}
	}

}