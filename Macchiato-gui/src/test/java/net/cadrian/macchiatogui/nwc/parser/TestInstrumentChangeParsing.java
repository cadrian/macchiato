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
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestInstrumentChangeParsing {

	@Test
	public void parsesStandaloneInstrumentChange() throws Exception {
		final Path file = Files.createTempFile("macchiato-instrument-change", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Instrument|Name:\"Flute\"|Patch:73|Bank:1,2|Trans:-12|DynVel:1,2,3,4,5,6,7,8|Pos:4.5|Wide:Y|Visibility:Always|Color:2\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final InstrumentChange change = (InstrumentChange) score.getStaff(0).getElement(1);
		assertEquals("Flute", change.getInstrument().getName());
		assertTrue(change.getInstrument().isSendPatch());
		assertEquals(73, change.getInstrument().getPatch());
		assertTrue(change.getInstrument().isSendBankSelect());
		assertEquals(1, change.getInstrument().getBankMSB());
		assertEquals(2, change.getInstrument().getBankLSB());
		assertEquals(-12, change.getInstrument().getTransposition());
		assertEquals(4, change.getInstrument().getDynVel(Dynamics.MEZZO_PIANO));
		assertEquals(4.5f, change.getPosition(0), 0.001f);
		assertTrue(change.isWide());
		assertEquals(Visibility.ALWAYS, change.getVisibility());
		assertEquals("2", change.getColor());
	}

}
