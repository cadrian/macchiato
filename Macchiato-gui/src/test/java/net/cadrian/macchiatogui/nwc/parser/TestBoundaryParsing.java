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
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiato.common.parser.ParserException;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestBoundaryParsing {

	@Test
	public void parsesAllBoundaryStylesFromNwcFixture() throws Exception {
		final Path fixture = Path.of(TestBoundaryParsing.class.getResource("/nwc/boundary-styles.nwctxt").toURI());
		final Score score = new NwcModelBuilder(fixture.toString()).read();
		final List<Boundary> boundaries = new ArrayList<>();
		for (final VisibleElement element : score.getStaff(0).getElements()) {
			boundaries.add((Boundary) element);
		}
		assertEquals(9, boundaries.size());

		assertEquals(BoundaryStyle.COLLAPSE, boundaries.get(0).getStyle());

		final Boundary gap = boundaries.get(1);
		assertEquals(BoundaryStyle.GAP, gap.getStyle());
		assertEquals(200, gap.getWidth());
		assertFalse(gap.isSystemConnections());

		final Boundary newSystem = boundaries.get(2);
		assertEquals(BoundaryStyle.NEW_SYSTEM, newSystem.getStyle());
		assertFalse(newSystem.isNewPage());

		final Boundary newPage = boundaries.get(3);
		assertEquals(BoundaryStyle.NEW_SYSTEM, newPage.getStyle());
		assertTrue(newPage.isNewPage());

		final Boundary newSize = boundaries.get(4);
		assertEquals(BoundaryStyle.NEW_SIZE, newSize.getStyle());
		assertEquals(22, newSize.getUpper());
		assertEquals(20, newSize.getLower());

		assertEquals(BoundaryStyle.RESET, boundaries.get(5).getStyle());
		assertEquals(BoundaryStyle.END_COLLAPSE, boundaries.get(6).getStyle());

		final Boundary connectedGap = boundaries.get(7);
		assertEquals(BoundaryStyle.GAP, connectedGap.getStyle());
		assertEquals(320, connectedGap.getWidth());
		assertTrue(connectedGap.isSystemConnections());

		final Boundary hidden = boundaries.get(8);
		assertEquals(BoundaryStyle.COLLAPSE, hidden.getStyle());
		assertEquals(Visibility.NEVER, hidden.getVisibility());
	}

	@Test
	public void rejectsUnknownBoundaryStyle() throws Exception {
		final Path file = Files.createTempFile("macchiato-boundary-invalid", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Boundary|Style:Bogus\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			try {
				new NwcModelBuilder(file.toString()).read();
				fail("Expected ParserException");
			} catch (final ParserException e) {
				assertTrue(e.getMessage().contains("Invalid value"));
			}
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
