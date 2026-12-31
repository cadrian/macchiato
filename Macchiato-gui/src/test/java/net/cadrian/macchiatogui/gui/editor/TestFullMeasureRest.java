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
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestFullMeasureRest {

	@Test
	public void wholeRestSpansThreeQuartersInThreeFour() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|TimeSig|Signature:3/4\n"
				+ "|Rest|Dur:Whole\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement rest = findRest(staff);
			assertEquals(3 * NoteDuration.Tick.QUARTER, rest.getDuration());
		});
	}

	@Test
	public void wholeRestStillSpansFourQuartersInFourFour() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|TimeSig|Signature:4/4\n"
				+ "|Rest|Dur:Whole\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final PositionedMusicalElement rest = findRest(staff);
			assertEquals(4 * NoteDuration.Tick.QUARTER, rest.getDuration());
		});
	}

	private static PositionedMusicalElement findRest(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final PositionedMusicalElement element
					&& element.getModelElement() instanceof Rest) {
				return element;
			}
		}
		throw new AssertionError("no rest found");
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-full-rest", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		return holder[0];
	}

}
