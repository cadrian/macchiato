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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestMpcParsing {

	@Test
	public void parsesObservedTempoMpc() throws Exception {
		final Score score = parse("|MPC|Controller:tempo|Style:Linear Sweep|TimeRes:Quarter|SweepRes:2"
				+ "|Pt1:0,50|Pt2:17,70|Pos:8|Wide:Y|Placement:AsStaffSignature\n");
		final Mpc mpc = (Mpc) score.getStaff(0).getElement(1);
		assertEquals(MpcController.TEMPO, mpc.getController());
		assertEquals(MpcStyle.LINEAR_SWEEP, mpc.getStyle());
		assertEquals(NoteDuration.QUARTER, mpc.getTimeResolution());
		assertEquals(2, mpc.getSweepResolution());
		assertEquals(2, mpc.getPoints().size());
		assertEquals(Integer.valueOf(0), mpc.getPoints().get(0).getTimeOffset());
		assertEquals(50, mpc.getPoints().get(0).getValue());
		assertEquals(Integer.valueOf(17), mpc.getPoints().get(1).getTimeOffset());
		assertEquals(70, mpc.getPoints().get(1).getValue());
		assertEquals(8f, mpc.getPosition(0), 0.001f);
		assertTrue(mpc.isWide());
		assertEquals(TextPlacement.AS_STAFF_SIGNATURE, mpc.getPlacement());
		assertEquals(Visibility.NEVER, mpc.getVisibility());
	}

	@Test
	public void parsesAbsoluteEmptyOffsetAndUnknownController() throws Exception {
		final Score score = parse("|MPC|Controller:custom|Style:Absolute|TimeRes:Sixtyfourth|SweepRes:4"
				+ "|Pt1:0,10|Pt2:,20|Pt3:5,30|Visibility:Always|Pos:-2\n");
		final Mpc mpc = (Mpc) score.getStaff(0).getElement(1);
		assertNull(mpc.getController());
		assertEquals("custom", mpc.getRawController());
		assertEquals(MpcStyle.ABSOLUTE, mpc.getStyle());
		assertEquals(NoteDuration.SIXTY_FOURTH, mpc.getTimeResolution());
		assertEquals(4, mpc.getSweepResolution());
		assertEquals(3, mpc.getPoints().size());
		assertTrue(mpc.getPoints().get(1).isReset());
		assertEquals(20, mpc.getPoints().get(1).getValue());
		assertEquals(Integer.valueOf(5), mpc.getPoints().get(2).getTimeOffset());
		assertEquals(Visibility.ALWAYS, mpc.getVisibility());
		assertEquals(-2f, mpc.getPosition(0), 0.001f);
	}

	@Test
	public void mapsAllKnownControllerLabels() {
		for (final MpcController controller : MpcController.values()) {
			assertEquals(controller, MpcController.of(controller.getLabel()));
			assertEquals(controller, MpcController.of(controller.getShortCode()));
		}
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-mpc-parse", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n" + body
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
