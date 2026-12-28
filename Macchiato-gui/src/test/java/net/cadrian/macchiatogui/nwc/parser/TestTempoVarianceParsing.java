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
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestTempoVarianceParsing {

	@Test
	public void parsesTempoVarianceFields() throws Exception {
		final Path file = Files.createTempFile("macchiato-tempovar", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Tempo|Base:4th|Tempo:60|Pos:0\n"
					+ "|TempoVariance|Style:Accelerando|Pause:4|Justify:Center|Placement:AtNextNote|Pos:3|Visibility:Never\n"
					+ "|TempoVariance|Style:Fermata|Pause:2|Pos:-2\n"
					+ "|TempoVariance|Style:Breath Mark|Pos:1\n"
					+ "|TempoVariance|Style:Caesura|Pos:1\n"
					+ "|Tempo|Base:4th|Tempo:120|Pos:0\n!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final TempoVariance accel = (TempoVariance) score.getStaff(0).getElement(2);
		assertEquals(TempoVarianceStyle.ACCELERANDO, accel.getStyle());
		assertEquals(4, accel.getPause());
		assertEquals(TextJustify.CENTER, accel.getJustify());
		assertEquals(TextPlacement.AT_NEXT_NOTE, accel.getPlacement());
		assertEquals(3f, accel.getPosition(0), 0.001f);
		assertEquals(Visibility.NEVER, accel.getVisibility());
		final TempoVariance fermata = (TempoVariance) score.getStaff(0).getElement(3);
		assertEquals(TempoVarianceStyle.FERMATA, fermata.getStyle());
		assertEquals(2, fermata.getPause());
		assertEquals(TempoVarianceStyle.BREATH_MARK,
				((TempoVariance) score.getStaff(0).getElement(4)).getStyle());
		assertEquals(TempoVarianceStyle.CAESURA,
				((TempoVariance) score.getStaff(0).getElement(5)).getStyle());
	}

}
