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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Score;

public class TestFlowParsing {

	@Test
	public void toleratesStubbedFlowElement() throws Exception {
		final Path file = Files.createTempFile("macchiato-flow-parse", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
					+ "|Flow|Style:Segno|Pos:15\n|Flow|Style:ToCoda|Pos:20|Justify:Right|Visibility:Always\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(file.toString()).read();
			assertEquals(0, score.getStaff(0).getElementsCount());
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
