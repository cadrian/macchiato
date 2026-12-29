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

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Regression test for cross-staff alignment cycles when two staves order the
 * same event types differently in one time slice.
 */
public class TestLayoutConstraintConflict {

	@Test
	public void conflictingBarAndDynamicOrderDoesNotGrowPositions() throws Exception {
		final Dynamic dynamicA = dynamic();
		final Bar barA = bar();
		final Dynamic dynamicB = dynamic();
		final Bar barB = bar();
		final Score score = score(
				staff("A", dynamicA, barA, rest()),
				staff("B", barB, dynamicB, rest()));

		final ScoreEditor editor = build(score);
		SwingUtilities.invokeAndWait(() -> {
			Assert.assertTrue("layout should stay compact, got " + editor.getPreferredSize().width,
					editor.getPreferredSize().width < 1000);
			final BarElement viewBarA = (BarElement) editor.getStaves().get(0).findViewElement(barA);
			final BarElement viewBarB = (BarElement) editor.getStaves().get(1).findViewElement(barB);
			Assert.assertNotNull(viewBarA);
			Assert.assertNotNull(viewBarB);
			Assert.assertEquals("structural bar alignment should be preserved",
					viewBarA.getPosition(), viewBarB.getPosition(), 1e-6);
			Assert.assertTrue(findViewElement(editor, dynamicA).getPosition() < 1000);
			Assert.assertTrue(findViewElement(editor, dynamicB).getPosition() < 1000);
		});
	}

	@Test
	public void consistentOrderKeepsCrossStaffAlignment() throws Exception {
		final Bar barA = bar();
		final Dynamic dynamicA = dynamic();
		final Bar barB = bar();
		final Dynamic dynamicB = dynamic();
		final Score score = score(
				staff("A", barA, dynamicA, rest()),
				staff("B", barB, dynamicB, rest()));

		final ScoreEditor editor = build(score);
		SwingUtilities.invokeAndWait(() -> {
			final MusicalElement viewBarA = editor.getStaves().get(0).findViewElement(barA);
			final MusicalElement viewBarB = editor.getStaves().get(1).findViewElement(barB);
			final MusicalElement viewDynamicA = editor.getStaves().get(0).findViewElement(dynamicA);
			final MusicalElement viewDynamicB = editor.getStaves().get(1).findViewElement(dynamicB);
			Assert.assertEquals(viewBarA.getPosition(), viewBarB.getPosition(), 1e-6);
			Assert.assertEquals(viewDynamicA.getPosition(), viewDynamicB.getPosition(), 1e-6);
		});
	}

	private static MusicalElement findViewElement(final ScoreEditor editor, final VisibleElement model) {
		for (final StaffEditor staff : editor.getStaves()) {
			final MusicalElement result = staff.findViewElement(model);
			if (result != null) {
				return result;
			}
		}
		throw new AssertionError("no view element for " + model);
	}

	private static ScoreEditor build(final Score score) throws Exception {
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Score score(final Staff... staves) {
		final Score result = new Score("test");
		for (final Staff staff : staves) {
			result.addStaff(staff);
		}
		return result;
	}

	private static Staff staff(final String name, final VisibleElement... elements) {
		final Staff result = new Staff();
		result.setName(name);
		for (final VisibleElement element : elements) {
			result.addElement(element);
		}
		return result;
	}

	private static Dynamic dynamic() {
		final Dynamic result = new Dynamic();
		result.setStyle(DynamicStyle.mf);
		result.setPosition(0, 7f);
		return result;
	}

	private static Bar bar() {
		final Bar result = new Bar();
		result.setStyle(BarStyle.SINGLE);
		return result;
	}

	private static Rest rest() {
		final Rest result = new Rest();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		result.setDuration(duration);
		result.setPosition(0, 0f);
		return result;
	}

}
