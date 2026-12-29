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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcPoint;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestMpcMgz {

	@Test
	public void mpcRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final Mpc mpc = new Mpc();
		mpc.setController(MpcController.EXPRESSION);
		mpc.setStyle(MpcStyle.ABSOLUTE);
		mpc.setTimeResolution(NoteDuration.SIXTEENTH);
		mpc.setSweepResolution(3);
		mpc.setPlacement(TextPlacement.AT_NEXT_NOTE);
		mpc.setVisibility(Visibility.ALWAYS);
		mpc.setPosition(0, 4.5f);
		mpc.clearPoints();
		mpc.addPoint(new MpcPoint(0, 10));
		mpc.addPoint(new MpcPoint(null, 90));
		staff.addElement(mpc);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-mpc-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Mpc read = (Mpc) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertEquals(MpcController.EXPRESSION, read.getController());
			assertEquals(MpcStyle.ABSOLUTE, read.getStyle());
			assertEquals(NoteDuration.SIXTEENTH, read.getTimeResolution());
			assertEquals(3, read.getSweepResolution());
			assertEquals(TextPlacement.AT_NEXT_NOTE, read.getPlacement());
			assertEquals(Visibility.ALWAYS, read.getVisibility());
			assertEquals(4.5f, read.getPosition(0), 0.001f);
			assertEquals(2, read.getPoints().size());
			assertEquals(Integer.valueOf(0), read.getPoints().get(0).getTimeOffset());
			assertEquals(10, read.getPoints().get(0).getValue());
			assertNull(read.getPoints().get(1).getTimeOffset());
			assertEquals(90, read.getPoints().get(1).getValue());
			assertTrue(read.isWide());
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void unknownControllerRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final Mpc mpc = new Mpc();
		mpc.setRawController("custom");
		staff.addElement(mpc);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-mpc-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final Mpc read = (Mpc) new MgzScoreReader().read(path).score().getStaff(0).getElement(0);
			assertNull(read.getController());
			assertEquals("custom", read.getRawController());
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
