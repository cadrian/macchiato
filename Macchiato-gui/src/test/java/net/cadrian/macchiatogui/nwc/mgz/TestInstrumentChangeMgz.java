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
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestInstrumentChangeMgz {

	@Test
	public void instrumentChangeRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final InstrumentChange change = new InstrumentChange();
		change.getInstrument().setName("Flute");
		change.getInstrument().setSendPatch(true);
		change.getInstrument().setPatch(73);
		change.getInstrument().setSendBankSelect(true);
		change.getInstrument().setBankMSB(1);
		change.getInstrument().setBankLSB(2);
		change.getInstrument().setTransposition(-12);
		change.getInstrument().setPitchBendRangeEnabled(true);
		change.getInstrument().setPitchBendRange(7);
		change.getInstrument().setDynVel(Dynamics.PIANO, 42);
		change.setPosition(0, 3f);
		change.setWide(true);
		staff.addElement(change);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-instrument-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final InstrumentChange read = (InstrumentChange) new MgzScoreReader().read(path).score().getStaff(0)
					.getElement(0);
			assertEquals("Flute", read.getInstrument().getName());
			assertTrue(read.getInstrument().isSendPatch());
			assertEquals(73, read.getInstrument().getPatch());
			assertTrue(read.getInstrument().isSendBankSelect());
			assertEquals(1, read.getInstrument().getBankMSB());
			assertEquals(2, read.getInstrument().getBankLSB());
			assertEquals(-12, read.getInstrument().getTransposition());
			assertTrue(read.getInstrument().isPitchBendRangeEnabled());
			assertEquals(7, read.getInstrument().getPitchBendRange());
			assertEquals(42, read.getInstrument().getDynVel(Dynamics.PIANO));
			assertEquals(3f, read.getPosition(0), 0.001f);
			assertTrue(read.isWide());
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
