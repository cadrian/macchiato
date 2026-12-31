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
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestBoundaryMgz {

	@Test
	public void boundaryRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final Boundary gap = new Boundary();
		gap.setStyle(BoundaryStyle.GAP);
		gap.setWidth(200);
		gap.setSystemConnections(true);
		gap.setVisibility(Visibility.NEVER);
		staff.addElement(gap);
		final Boundary newSystem = new Boundary();
		newSystem.setStyle(BoundaryStyle.NEW_SYSTEM);
		newSystem.setNewPage(true);
		staff.addElement(newSystem);
		final Boundary newSize = new Boundary();
		newSize.setStyle(BoundaryStyle.NEW_SIZE);
		newSize.setUpper(22);
		newSize.setLower(20);
		staff.addElement(newSize);
		score.addStaff(staff);

		final Path path = Files.createTempFile("macchiato-boundary-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Score read = new MgzScoreReader().read(path).score();
			final Boundary readGap = (Boundary) read.getStaff(0).getElement(0);
			assertEquals(BoundaryStyle.GAP, readGap.getStyle());
			assertEquals(200, readGap.getWidth());
			assertTrue(readGap.isSystemConnections());
			assertEquals(Visibility.NEVER, readGap.getVisibility());

			final Boundary readNewSystem = (Boundary) read.getStaff(0).getElement(1);
			assertEquals(BoundaryStyle.NEW_SYSTEM, readNewSystem.getStyle());
			assertTrue(readNewSystem.isNewPage());
			assertFalse(readNewSystem.isSystemConnections());

			final Boundary readNewSize = (Boundary) read.getStaff(0).getElement(2);
			assertEquals(BoundaryStyle.NEW_SIZE, readNewSize.getStyle());
			assertEquals(22, readNewSize.getUpper());
			assertEquals(20, readNewSize.getLower());
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
