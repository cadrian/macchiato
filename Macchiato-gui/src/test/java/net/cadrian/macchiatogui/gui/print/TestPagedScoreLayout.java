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
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;

public class TestPagedScoreLayout {

	private static final double PRINT_ZOOM = 35.0;
	private static final int DPI = 96;

	@Test
	public void pagedLayoutMatchesEditorPositionsForSingleAndMultiStaff() throws Exception {
		final Score printScore = simpleScore(1, 2, false);
		final Score editorScore = simpleScore(1, 2, false);
		final List<List<Double>> paged = pagedPositions(printScore);
		final List<List<Double>> editor = editorPositions(editorScore);
		assertEquals(1, paged.size());
		assertEquals(editor.size(), paged.size());
		for (int staff = 0; staff < editor.size(); staff++) {
			assertEquals(editor.get(staff).size(), paged.get(staff).size());
			for (int i = 0; i < editor.get(staff).size(); i++) {
				assertEquals("single staff element " + i, editor.get(staff).get(i), paged.get(staff).get(i), 0.01);
			}
		}

		final Score printMulti = simpleScore(2, 2, true);
		final Score editorMultiScore = simpleScore(2, 2, true);
		final List<List<Double>> pagedMulti = pagedPositions(printMulti);
		final List<List<Double>> editorMultiPositions = editorPositions(editorMultiScore);
		assertEquals(2, pagedMulti.size());
		for (int staff = 0; staff < editorMultiPositions.size(); staff++) {
			assertEquals(editorMultiPositions.get(staff).size(), pagedMulti.get(staff).size());
			for (int i = 0; i < editorMultiPositions.get(staff).size(); i++) {
				assertEquals("multi staff " + staff + " element " + i, editorMultiPositions.get(staff).get(i),
						pagedMulti.get(staff).get(i), 0.01);
			}
		}
	}

	@Test
	public void pagedLayoutJustifiesSystemsAndKeepsLastRaggedUnlessExtended() {
		final Score score = simpleScore(1, 3, false);
		final PrintView wideView = buildPrintView(score);
		final MeasureIndex wideIndex = MeasureIndex.build(wideView);
		final PagedScoreLayout.Result wide = PagedScoreLayout.layout(wideView, wideIndex, settings(score, 100000.0));
		final SystemBreak wideSystem = wide.systems().get(0).breakInfo();
		final List<Double> natural = wideSystem.naturalMeasureWidths();
		final double targetAvailable = natural.get(0) + natural.get(1) + 1.0;

		final PrintView narrowView = buildPrintView(score);
		final MeasureIndex narrowIndex = MeasureIndex.build(narrowView);
		final double startGap = SystemStartElements.startGap(settings(score, 100000.0).getStaffZoom());
		final double contentPixels = targetAvailable + wide.breakResult().indent() + startGap;
		final PagedScoreLayout.Result narrow = PagedScoreLayout.layout(narrowView, narrowIndex,
				settings(score, contentPixels));
		assertEquals(2, narrow.systems().size());
		final PagedSystem first = narrow.systems().get(0);
		final PagedSystem last = narrow.systems().get(1);
		assertFalse(first.breakInfo().ragged());
		assertEquals(first.breakInfo().width(), first.width(), 0.01);
		assertTrue(first.width() > first.naturalWidth());
		assertTrue(last.breakInfo().ragged());
		assertEquals(last.naturalWidth(), last.width(), 0.01);

		score.getProperties().getPageSetup().setExtendLastSystem(true);
		final PrintView extendView = buildPrintView(score);
		final MeasureIndex extendIndex = MeasureIndex.build(extendView);
		final PagedScoreLayout.Result extended = PagedScoreLayout.layout(extendView, extendIndex,
				settings(score, contentPixels));
		final PagedSystem extendedLast = extended.systems().get(extended.systems().size() - 1);
		assertFalse(extendedLast.breakInfo().ragged());
		assertEquals(extendedLast.breakInfo().width(), extendedLast.width(), 0.01);
	}

	@Test
	public void boundaryEventsBelongToOnlyOneSystem() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		final Bar forcedBar = new Bar();
		forcedBar.setSysBreak(true);
		staff.addElement(forcedBar);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintView view = buildPrintView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final PagedScoreLayout.Result result = PagedScoreLayout.layout(view, index, settings(score, 100000.0));
		assertEquals(2, result.systems().size());
		final PagedSystem first = result.systems().get(0);
		final PagedSystem second = result.systems().get(1);
		final long boundary = first.breakInfo().endTick();
		assertEquals(boundary, second.breakInfo().startTick());
		assertTrue(containsAtTick(first.timeSlices(), boundary, BarElement.class));
		assertFalse(containsAtTick(first.timeSlices(), boundary, PositionedMusicalElement.class));
		assertTrue(containsAtTick(second.timeSlices(), boundary, PositionedMusicalElement.class));
		assertFalse(containsAtTick(second.timeSlices(), boundary, BarElement.class));
	}

	@Test
	public void openRepeatAtSystemEndIsDeferredToNextSystemStart() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		final Bar openRepeat = new Bar();
		openRepeat.setStyle(BarStyle.MASTER_REPEAT_OPEN);
		openRepeat.setSysBreak(true);
		staff.addElement(openRepeat);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintView view = buildPrintView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final PagedScoreLayout.Result result = PagedScoreLayout.layout(view, index, settings(score, 100000.0));
		assertEquals(2, result.systems().size());
		final PagedSystem first = result.systems().get(0);
		final PagedSystem second = result.systems().get(1);
		assertTrue(first.openRepeatDeferredAtEnd());
		assertEquals(BarStyle.MASTER_REPEAT_OPEN, second.openRepeatAtStart());
		assertTrue(containsAtTick(first.timeSlices(), first.breakInfo().endTick(), BarElement.class));
		assertTrue(containsAtTick(second.timeSlices(), second.breakInfo().startTick(), BarElement.class));
	}

	@Test
	public void excludedBoundaryEventDoesNotDisconnectEndBarline() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note());
		final SustainPedal pedal = new SustainPedal();
		pedal.setStatus(SustainPedal.Status.Released);
		pedal.setPosition(0, 0f);
		staff.addElement(pedal);
		final Bar forced = new Bar();
		forced.setSysBreak(true);
		staff.addElement(forced);
		staff.addElement(note());
		staff.addElement(new Bar());
		score.addStaff(staff);
		final PrintView view = buildPrintView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final PagedScoreLayout.Result result = PagedScoreLayout.layout(view, index, settings(score, 100000.0));
		assertEquals(2, result.systems().size());
		final PagedSystem first = result.systems().get(0);
		final List<TimeSlice> slices = first.timeSlices();
		assertTrue(slices.size() >= 2);
		assertTrue(slices.get(slices.size() - 2).getPosition() < slices.get(slices.size() - 1).getPosition());
		assertEquals(first.breakInfo().width(), first.width(), 0.01);
	}

	@Test
	public void multiStaffSameTimeEventsStayAligned() {
		final Score score = simpleScore(2, 2, true);
		final PrintView view = buildPrintView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final PagedScoreLayout.Result result = PagedScoreLayout.layout(view, index, settings(score, 100000.0));
		assertEquals(1, result.systems().size());
		final List<TimeSlice> slices = result.systems().get(0).timeSlices();
		final Map<Long, Map<Integer, List<Double>>> positions = new HashMap<>();
		for (final TimeSlice slice : slices) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				if (slice.getEvent(i) instanceof final BarElement bar) {
					positions.computeIfAbsent(slice.getTime(), t -> new HashMap<>())
						.computeIfAbsent(bar.getStaff().getIndex(), s -> new ArrayList<>())
						.add(bar.getPosition());
				}
			}
		}
		assertFalse(positions.isEmpty());
		for (final Map<Integer, List<Double>> perStaff : positions.values()) {
			assertEquals(2, perStaff.size());
			final List<Double> first = new ArrayList<>(perStaff.get(0));
			final List<Double> second = new ArrayList<>(perStaff.get(1));
			Collections.sort(first);
			Collections.sort(second);
			assertEquals(first.size(), second.size());
			for (int i = 0; i < first.size(); i++) {
				assertEquals(first.get(i), second.get(i), 0.01);
			}
		}
	}

	@Test
	public void durationPaddingChangesPrintedSpacingAndDefaultsTrue() {
		final Score score = simpleScore(1, 2, false);
		assertTrue(score.getProperties().getPageSetup().isDurationPadding());
		score.getProperties().getPageSetup().setDurationPadding(true);
		final PrintView paddedView = buildPrintView(score);
		final MeasureIndex paddedIndex = MeasureIndex.build(paddedView);
		final PagedScoreLayout.Result padded = PagedScoreLayout.layout(paddedView, paddedIndex,
				settings(score, 100000.0));
		final double paddedWidth = padded.systems().get(0).width();

		score.getProperties().getPageSetup().setDurationPadding(false);
		final PrintView unpaddedView = buildPrintView(score);
		final MeasureIndex unpaddedIndex = MeasureIndex.build(unpaddedView);
		final PagedScoreLayout.Result unpadded = PagedScoreLayout.layout(unpaddedView, unpaddedIndex,
				settings(score, 100000.0));
		final double unpaddedWidth = unpadded.systems().get(0).width();
		assertTrue("padded=" + paddedWidth + " unpadded=" + unpaddedWidth, paddedWidth > unpaddedWidth);
	}

	private static boolean containsAtTick(final List<TimeSlice> slices, final long tick,
			final Class<?> eventType) {
		for (final TimeSlice slice : slices) {
			if (slice.getTime() != tick) {
				continue;
			}
			for (int i = 0; i < slice.getEventsCount(); i++) {
				if (eventType.isInstance(slice.getEvent(i))) {
					return true;
				}
			}
		}
		return false;
	}

	private static List<List<Double>> pagedPositions(final Score score) {
		final PrintView view = buildPrintView(score);
		final MeasureIndex index = MeasureIndex.build(view);
		final PagedScoreLayout.Result result = PagedScoreLayout.layout(view, index, settings(score, 100000.0));
		final List<List<Double>> positions = new ArrayList<>();
		for (final StaffEditor staff : view.getStaves()) {
			final List<Double> staffPositions = new ArrayList<>();
			final double origin = staff.getElement(0).getPosition();
			for (int i = 0; i < staff.getElementsCount(); i++) {
				staffPositions.add(staff.getElement(i).getPosition() - origin);
			}
			positions.add(staffPositions);
		}
		return positions;
	}

	private static List<List<Double>> editorPositions(final Score score) throws Exception {
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		assertEquals(PRINT_ZOOM, editor.getZoom(), 0.001);
		final List<List<Double>> positions = new ArrayList<>();
		for (final StaffEditor staff : editor.getStaves()) {
			final List<Double> staffPositions = new ArrayList<>();
			final double origin = staff.getElement(0).getPosition();
			for (int i = 0; i < staff.getElementsCount(); i++) {
				staffPositions.add(staff.getElement(i).getPosition() - origin);
			}
			positions.add(staffPositions);
		}
		return positions;
	}

	private static Score simpleScore(final int staffCount, final int measureCount, final boolean grouped) {
		final Score score = new Score("test");
		for (int s = 0; s < staffCount; s++) {
			final Staff staff = new Staff();
			if (grouped && s == 0) {
				staff.getProperties().getWithNextStaff().setBrace(true);
			}
			staff.addElement(new Clef());
			for (int m = 0; m < measureCount; m++) {
				staff.addElement(note());
				staff.addElement(new Bar());
			}
			score.addStaff(staff);
		}
		return score;
	}

	private static PrintView buildPrintView(final Score score) {
		return new PrintViewBuilder().build(new ApplicationContext(), score, PRINT_ZOOM);
	}

	private static PrintSettings settings(final Score score, final double contentPixels) {
		final double widthPoints = contentPixels * 72.0 / DPI;
		final double heightPoints = 20000.0 * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, heightPoints,
				PageOrientation.PORTRAIT, DPI);
		return PrintSettings.forScore(score, paper, 1.0);
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

}
