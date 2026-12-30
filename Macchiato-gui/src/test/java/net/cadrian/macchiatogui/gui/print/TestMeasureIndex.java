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
package net.cadrian.macchiatogui.gui.print;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.MeasureCounter;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestMeasureIndex {

	private static final double ZOOM = 30.0;

	@Test
	public void numbersMeasuresAndSkipsExcludedBars() {
		final Score score = new Score("test");
		final Staff staff = staff();
		final Bar firstEnd = bar(false, false);
		final Bar excludedEnd = bar(true, false);
		final Bar lastEnd = bar(false, false);
		staff.addElement(note(NoteDuration.QUARTER));
		staff.addElement(firstEnd);
		staff.addElement(note(NoteDuration.QUARTER));
		staff.addElement(excludedEnd);
		staff.addElement(note(NoteDuration.QUARTER));
		staff.addElement(lastEnd);
		score.addStaff(staff);
		score.getProperties().getPageSetup().setStartingBar(1);

		final MeasureIndex index = MeasureIndex.build(buildView(score));
		assertEquals(3, index.getMeasures().size());
		final Measure m0 = index.getMeasures().get(0);
		final Measure m1 = index.getMeasures().get(1);
		final Measure m2 = index.getMeasures().get(2);
		assertEquals(0, m0.index());
		assertEquals(1, m0.measureNumber());
		assertSame(firstEnd, m0.bar());
		assertFalse(m0.excludeFromBarCount());
		assertEquals(1, m1.index());
		assertEquals(MeasureCounter.NUMBER_NONE, m1.measureNumber());
		assertFalse(m1.hasNumber());
		assertSame(excludedEnd, m1.bar());
		assertTrue(m1.excludeFromBarCount());
		assertEquals(2, m2.index());
		assertEquals(2, m2.measureNumber());
		assertSame(lastEnd, m2.bar());
		assertEquals(m0.endTick(), m1.startTick());
		assertEquals(m1.endTick(), m2.startTick());
		assertTrue(index.getMultiRestGroups().isEmpty());

		score.getProperties().getPageSetup().setStartingBar(5);
		final MeasureIndex shifted = MeasureIndex.build(buildView(score));
		assertEquals(5, shifted.getMeasures().get(0).measureNumber());
		assertEquals(MeasureCounter.NUMBER_NONE, shifted.getMeasures().get(1).measureNumber());
		assertEquals(6, shifted.getMeasures().get(2).measureNumber());
	}

	@Test
	public void pickupMeasureStartsAtMeasureZero() {
		final Score score = new Score("test");
		final Staff staff = staff();
		final Bar pickupEnd = bar(false, false);
		final Bar fullEnd = bar(false, false);
		staff.addElement(note(NoteDuration.QUARTER));
		staff.addElement(pickupEnd);
		for (int i = 0; i < 4; i++) {
			staff.addElement(note(NoteDuration.QUARTER));
		}
		staff.addElement(fullEnd);
		score.addStaff(staff);
		score.getProperties().getPageSetup().setStartingBar(0);

		final MeasureIndex index = MeasureIndex.build(buildView(score));
		assertEquals(2, index.getMeasures().size());
		final Measure pickup = index.getMeasures().get(0);
		final Measure full = index.getMeasures().get(1);
		assertEquals(0, pickup.measureNumber());
		assertTrue(pickup.hasNumber());
		assertEquals(1, full.measureNumber());
		final long pickupLength = pickup.endTick() - pickup.startTick();
		final long fullLength = full.endTick() - full.startTick();
		assertEquals(pickupLength * 4, fullLength);
	}

	@Test
	public void forcedSystemBreakComesFromTopPrintedStaffOnly() {
		final Score score = new Score("test");
		final Staff top = staff();
		final Bar topFirst = bar(false, true);
		final Bar topSecond = bar(false, false);
		top.addElement(note(NoteDuration.QUARTER));
		top.addElement(topFirst);
		top.addElement(note(NoteDuration.QUARTER));
		top.addElement(topSecond);
		final Staff bottom = staff();
		final Bar bottomFirst = bar(false, false);
		final Bar bottomSecond = bar(false, true);
		bottom.addElement(note(NoteDuration.QUARTER));
		bottom.addElement(bottomFirst);
		bottom.addElement(note(NoteDuration.QUARTER));
		bottom.addElement(bottomSecond);
		score.addStaff(top);
		score.addStaff(bottom);

		final MeasureIndex index = MeasureIndex.build(buildView(score));
		assertEquals(2, index.getMeasures().size());
		assertTrue(index.getMeasures().get(0).forcedSystemBreak());
		assertFalse(index.getMeasures().get(1).forcedSystemBreak());

		final Staff hidden = staff();
		hidden.getProperties().setVisible(false);
		hidden.addElement(note(NoteDuration.EIGHTH));
		hidden.addElement(bar(false, false));
		score.addStaff(hidden);
		final MeasureIndex visibleOnly = MeasureIndex.build(buildView(score));
		assertEquals(2, visibleOnly.getMeasures().size());
		assertTrue(visibleOnly.getMeasures().get(0).forcedSystemBreak());
		assertFalse(visibleOnly.getMeasures().get(1).forcedSystemBreak());
	}

	@Test
	public void multiMeasureRestGroupsConsecutiveMeasures() {
		final Score score = new Score("test");
		final Staff staff = staff();
		final MultiRestBar multiRest = new MultiRestBar();
		multiRest.setBarCount(3);
		staff.addElement(multiRest);
		staff.addElement(bar(false, false));
		score.addStaff(staff);

		final MeasureIndex index = MeasureIndex.build(buildView(score));
		assertEquals(3, index.getMeasures().size());
		assertEquals(1, index.getMultiRestGroups().size());
		final MultiRestGroup group = index.getMultiRestGroups().get(0);
		assertSame(multiRest, group.bar());
		assertEquals(0, group.firstMeasureIndex());
		assertEquals(3, group.measureCount());
		assertEquals(0, group.startTick());
		final Measure m0 = index.getMeasures().get(0);
		final Measure m1 = index.getMeasures().get(1);
		final Measure m2 = index.getMeasures().get(2);
		assertEquals(1, m0.measureNumber());
		assertEquals(2, m1.measureNumber());
		assertEquals(3, m2.measureNumber());
		assertSame(group, m0.multiRestGroup());
		assertSame(group, m1.multiRestGroup());
		assertSame(group, m2.multiRestGroup());
		assertEquals(group.endTick(), m2.endTick());
		final long barLength = m0.endTick() - m0.startTick();
		assertTrue(barLength > 0);
		assertEquals(barLength, m1.endTick() - m1.startTick());
		assertEquals(barLength, m2.endTick() - m2.startTick());
		assertEquals(m0.endTick(), m1.startTick());
		assertEquals(m1.endTick(), m2.startTick());
		assertNotNull(m0.bar());
		assertNotNull(m1.bar());
	}

	private static PrintView buildView(final Score score) {
		return new PrintViewBuilder().build(new ApplicationContext(), score, ZOOM);
	}

	private static Staff staff() {
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		return staff;
	}

	private static Note note(final NoteDuration duration) {
		final Note note = new Note();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, 0f);
		return note;
	}

	private static Bar bar(final boolean excludeFromBarCount, final boolean sysBreak) {
		final Bar bar = new Bar();
		bar.setExcludeFromBarCount(excludeFromBarCount);
		bar.setSysBreak(sysBreak);
		return bar;
	}

}
