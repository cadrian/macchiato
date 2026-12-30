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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestMeasureCounter {

	@Test
	public void allocatesSequentialNumbersAndSkipsExcludedBars() {
		final MeasureCounter counter = new MeasureCounter(5);
		assertEquals(5, counter.allocate(false));
		assertEquals(MeasureCounter.NUMBER_NONE, counter.allocate(true));
		assertEquals(6, counter.allocate(false));
		assertEquals(7, counter.getNextNumber());
		final MeasureCounter pickup = new MeasureCounter(0);
		assertEquals(0, pickup.allocate(false));
		assertEquals(1, pickup.allocate(false));
		final MeasureCounter negative = new MeasureCounter(-4);
		assertEquals(0, negative.allocate(false));
	}

	@Test
	public void editorBarsHeaderUsesSharedCounterForExcludedBars() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		staff.addElement(new Bar());
		staff.addElement(note());
		final Bar excluded = new Bar();
		excluded.setExcludeFromBarCount(true);
		staff.addElement(excluded);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		score.getProperties().getPageSetup().setStartingBar(1);
		final ScoreEditor editor = build(score);
		final AtomicReference<List<Integer>> numbers = new AtomicReference<>();
		SwingUtilities.invokeAndWait(() -> numbers.set(((ScoreEditorBarsHeader) editor.getBarsHeaderComponent())
			.getBarNumbers()));
		final List<Integer> values = numbers.get();
		assertTrue(values.size() >= 4);
		assertEquals(1, values.get(1).intValue());
		assertEquals(MeasureCounter.NUMBER_NONE, values.get(2).intValue());
		assertEquals(2, values.get(3).intValue());
	}

	@Test
	public void editorBarsHeaderHonorsStartingBarZero() throws Exception {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		staff.addElement(new Bar());
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		score.getProperties().getPageSetup().setStartingBar(0);
		final ScoreEditor editor = build(score);
		final AtomicReference<List<Integer>> numbers = new AtomicReference<>();
		SwingUtilities.invokeAndWait(() -> numbers.set(((ScoreEditorBarsHeader) editor.getBarsHeaderComponent())
			.getBarNumbers()));
		final List<Integer> values = numbers.get();
		assertTrue(values.size() >= 3);
		assertEquals(0, values.get(1).intValue());
		assertEquals(1, values.get(2).intValue());
		assertFalse(values.get(1).equals(MeasureCounter.NUMBER_NONE));
		assertTrue(values.get(1) >= 0);
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

	private static ScoreEditor build(final Score score) throws Exception {
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

}
