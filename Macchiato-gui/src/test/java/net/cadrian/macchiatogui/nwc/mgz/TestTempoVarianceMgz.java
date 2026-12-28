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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;

public class TestTempoVarianceMgz {

	@Test
	public void tempoVarianceRoundTrip() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		final TempoVariance tv = new TempoVariance();
		tv.setStyle(TempoVarianceStyle.FERMATA);
		tv.setPause(3);
		tv.setJustify(TextJustify.CENTER);
		tv.setPlacement(TextPlacement.AT_NEXT_NOTE);
		tv.setPosition(0, 5f);
		staff.addElement(tv);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-tempovar-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final TempoVariance read = (TempoVariance) new MgzScoreReader().read(path).score().getStaff(0)
					.getElement(0);
			assertEquals(TempoVarianceStyle.FERMATA, read.getStyle());
			assertEquals(3, read.getPause());
			assertEquals(TextJustify.CENTER, read.getJustify());
			assertEquals(TextPlacement.AT_NEXT_NOTE, read.getPlacement());
			assertEquals(5f, read.getPosition(0), 0.001f);
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
