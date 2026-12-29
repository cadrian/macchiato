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

import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Multi-staff monotonicity regression: uneven staff densities must converge
 * stably between repeated layout passes without shrinking earlier positions.
 */
public class TestTimeSlicesMonotonicSpacing {

	@Test
	public void unevenMultiStaffLayoutIsStableAndMonotonic() throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff(8, NoteDuration.EIGHTH));
		score.addStaff(staff(2, NoteDuration.HALF));
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();

		SwingUtilities.invokeAndWait(() -> {
			final List<List<Double>> before = snapshotPositions(editor);
			assertStrictlyIncreasing(editor.getStaves().get(0));
			assertStrictlyIncreasing(editor.getStaves().get(1));

			final ScoreLayout layout = new ScoreLayout(editor, (ScoreEditorBarsHeader) editor.getBarsHeader(),
					(ScoreEditorStavesHeader) editor.getStavesHeader(), editor.getStaves(), false, editor.getZoom());
			layout.solve(0, 0);
			layout.setSizes(0, 0);

			final List<List<Double>> after = snapshotPositions(editor);
			Assert.assertEquals(before.size(), after.size());
			for (int s = 0; s < before.size(); s++) {
				Assert.assertEquals(before.get(s).size(), after.get(s).size());
				for (int i = 0; i < before.get(s).size(); i++) {
					Assert.assertEquals("position changed on staff " + s + " element " + i,
							before.get(s).get(i), after.get(s).get(i), 1e-6);
				}
			}
		});
	}

	private static Staff staff(final int noteCount, final NoteDuration duration) {
		final Staff result = new Staff();
		result.setName("S");
		final Clef clef = new Clef();
		clef.setType(ClefType.TREBLE);
		result.addElement(clef);
		for (int i = 0; i < noteCount; i++) {
			final Note note = new Note();
			final Duration noteDuration = new Duration();
			noteDuration.setDuration(duration);
			note.setDuration(noteDuration);
			note.setPosition(0, (i % 4) - 1.5f);
			result.addElement(note);
		}
		return result;
	}

	private static List<List<Double>> snapshotPositions(final ScoreEditor editor) {
		final List<List<Double>> result = new ArrayList<>();
		for (final StaffEditor staff : editor.getStaves()) {
			final List<Double> positions = new ArrayList<>();
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (element instanceof PositionedMusicalElement) {
					positions.add(element.getPosition());
				}
			}
			result.add(positions);
		}
		return result;
	}

	private static void assertStrictlyIncreasing(final StaffEditor staff) {
		double previous = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final MusicalElement element = staff.getElement(i);
			if (element instanceof PositionedMusicalElement) {
				Assert.assertTrue("positions must increase: " + previous + " -> " + element.getPosition(),
						element.getPosition() > previous);
				previous = element.getPosition();
			}
		}
	}

}
