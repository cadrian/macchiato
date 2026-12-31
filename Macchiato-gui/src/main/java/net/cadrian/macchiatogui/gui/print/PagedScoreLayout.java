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

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreTimeSolver;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.gui.print.SystemStartElements.Starts;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;

/**
 * Solves each printed system independently with the existing time-slice
 * constraint solver, then applies horizontal justification to the solved
 * slices.
 */
public final class PagedScoreLayout {

	private static final double EPSILON = 0.01;

	public record Result(List<PagedSystem> systems, SystemBreaker.Result breakResult) {

		public Result {
			systems = List.copyOf(systems);
		}
	}

	private PagedScoreLayout() {
		// utility class
	}

	public static Result layout(final PrintView view, final MeasureIndex measureIndex, final PrintSettings settings) {
		final SystemBreaker.Result breaks = SystemBreaker.breakSystems(view, measureIndex, settings);
		return layout(view, measureIndex, settings, breaks);
	}

	public static Result layout(final PrintView view, final MeasureIndex measureIndex, final PrintSettings settings,
			final SystemBreaker.Result breaks) {
		final double zoom = settings.getStaffZoom();
		final List<SystemBreak> systemBreaks = breaks.systems();
		final PrintBoundaries boundaries = PrintBoundaries.inspect(view, zoom);
		final List<PagedSystem> pagedSystems = new ArrayList<>(systemBreaks.size());
		for (final SystemBreak systemBreak : systemBreaks) {
			final List<StaffEditor> systemStaves = boundaries.includedStaves(view.getStaves(), systemBreak.endTick());
			if (systemStaves.isEmpty()) {
				continue;
			}
			final Predicate<MusicalEvent> include = event -> includes(event, systemBreak, systemBreaks.size());
			final double startGap = SystemStartElements.startGap(zoom);
			final Map<Long, TimeSlice> timeMap = ScoreTimeSolver.buildTimeMap(systemStaves, true, zoom, include);
			final boolean openRepeatDeferredAtEnd = systemBreak.index() < systemBreaks.size() - 1
					&& findOpenRepeatStyle(systemStaves, systemBreak.endTick()) != null;
			final BarStyle openRepeatAtStart = systemBreak.index() > 0
					? findOpenRepeatStyle(systemStaves, systemBreak.startTick())
					: null;
			final Starts synthetic = SystemStartElements.build(systemStaves, systemBreak.startState(),
					systemBreak.startTick(), zoom, openRepeatAtStart);
			final List<MusicalEvent> syntheticEvents = new ArrayList<>();
			for (final StaffEditor staff : systemStaves) {
				final List<MusicalElement> elements = synthetic.elementsByStaff()
						.get(staff.getIndex());
				if (elements != null) {
					syntheticEvents.addAll(elements);
				}
			}
			ScoreTimeSolver.addStartEvents(timeMap, systemBreak.startTick(), true, zoom, syntheticEvents);
			final List<TimeSlice> timeSlices = new ArrayList<>(timeMap.values());
			ScoreTimeSolver.solveSlices(timeSlices, startGap, true, zoom);
			final List<PrintStaffGap> staffGaps = applyGaps(timeSlices, systemBreak, boundaries, systemStaves, zoom);
			final double naturalWidth = contentWidth(timeSlices, zoom);
			final double targetVisualWidth = systemBreak.ragged() ? naturalWidth
					: Math.max(naturalWidth, systemBreak.width());
			final double extra = targetVisualWidth - naturalWidth;
			if (extra > EPSILON && timeSlices.size() > 1) {
				final double[] additions = HorizontalJustifier.distribute(extra, timeSlices.size() - 1);
				double shift = 0.0;
				for (int i = 1; i < timeSlices.size(); i++) {
					shift += additions[i - 1];
					final TimeSlice slice = timeSlices.get(i);
					slice.setPosition(slice.getPosition() + shift);
				}
			}
			final double visualWidth = contentWidth(timeSlices, zoom);
			pagedSystems.add(new PagedSystem(systemBreak, timeSlices, naturalWidth, visualWidth, openRepeatAtStart,
					openRepeatDeferredAtEnd, staffGaps, systemStaves));
		}
		return new Result(pagedSystems, breaks);
	}

	private static BarStyle findOpenRepeatStyle(final List<StaffEditor> staves, final long tick) {
		for (final StaffEditor staff : staves) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final var element = staff.getElement(i);
				if (element instanceof final BarElement bar && bar.getStartTime() == tick
						&& bar.getModelElement() != null && isOpenRepeat(bar.getModelElement().getStyle())) {
					return bar.getModelElement().getStyle();
				}
			}
		}
		return null;
	}

	private static List<PrintStaffGap> applyGaps(final List<TimeSlice> timeSlices, final SystemBreak systemBreak,
			final PrintBoundaries boundaries, final List<StaffEditor> staves, final double zoom) {
		final Set<Integer> systemStaffIndexes = new HashSet<>();
		for (final StaffEditor staff : staves) {
			systemStaffIndexes.add(staff.getIndex());
		}
		final Map<Long, Double> widthsByTick = new TreeMap<>();
		for (final PrintBoundaries.Gap gap : boundaries.gaps()) {
			if (systemStaffIndexes.contains(gap.printedStaffIndex()) && gap.tick() >= systemBreak.startTick()
					&& gap.tick() < systemBreak.endTick()) {
				widthsByTick.merge(gap.tick(), gap.width(), Math::max);
			}
		}
		final List<PrintStaffGap> result = new ArrayList<>();
		for (final Map.Entry<Long, Double> entry : widthsByTick.entrySet()) {
			final long tick = entry.getKey();
			final TimeSlice slice = findSlice(timeSlices, tick);
			if (slice == null) {
				continue;
			}
			final Map<Integer, Integer> gapIndexes = gapElementIndexes(boundaries, tick, staves);
			final boolean[] before = new boolean[slice.getEventsCount()];
			double gapStart = slice.getPosition();
			for (int i = 0; i < slice.getEventsCount(); i++) {
				final MusicalEvent event = slice.getEvent(i);
				before[i] = isBeforeGap(event, gapIndexes);
				if (before[i]) {
					gapStart = Math.max(gapStart,
							event.getPosition() + event.getPreferredWidth(true, zoom));
				}
			}
			final double shift = entry.getValue();
			for (int i = 0; i < slice.getEventsCount(); i++) {
				if (!before[i]) {
					slice.getEvent(i).setPosition(slice.getEvent(i).getPosition() + shift);
				}
			}
			for (final TimeSlice candidate : timeSlices) {
				if (candidate.getTime() > tick) {
					candidate.setPosition(candidate.getPosition() + shift);
				}
			}
			for (final PrintBoundaries.Gap gap : boundaries.gapsAtTick(tick)) {
				if (systemStaffIndexes.contains(gap.printedStaffIndex())) {
					result.add(new PrintStaffGap(gap.printedStaffIndex(), gapStart, gap.width()));
				}
			}
		}
		return result;
	}

	private static Map<Integer, Integer> gapElementIndexes(final PrintBoundaries boundaries, final long tick,
			final List<StaffEditor> staves) {
		final Map<Integer, Integer> result = new HashMap<>();
		final Set<Integer> requested = new HashSet<>();
		for (final PrintBoundaries.Gap gap : boundaries.gapsAtTick(tick)) {
			requested.add(gap.printedStaffIndex());
		}
		for (final StaffEditor staff : staves) {
			if (!requested.contains(staff.getIndex())) {
				continue;
			}
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final BoundaryElement boundary
						&& boundary.getModelElement() != null
						&& boundary.getModelElement().getStyle() == BoundaryStyle.GAP
						&& Math.max(0, boundary.getStartTime()) == tick) {
					result.put(staff.getIndex(), i);
					break;
				}
			}
		}
		return result;
	}

	private static boolean isBeforeGap(final MusicalEvent event, final Map<Integer, Integer> gapIndexes) {
		final StaffEditor staff = event.getStaff();
		if (staff != null) {
			final Integer gapIndex = gapIndexes.get(staff.getIndex());
			if (gapIndex != null) {
				final int eventIndex = staffElementIndex(staff, event);
				return eventIndex >= 0 ? eventIndex < gapIndex : isStructuralEvent(event);
			}
		}
		return isStructuralEvent(event);
	}

	private static int staffElementIndex(final StaffEditor staff, final MusicalEvent event) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == event) {
				return i;
			}
		}
		return -1;
	}

	private static boolean isStructuralEvent(final MusicalEvent event) {
		return event instanceof ClefElement || event instanceof KeySignatureElement
				|| event instanceof TimeSignatureElement || event instanceof BarElement;
	}

	private static TimeSlice findSlice(final List<TimeSlice> timeSlices, final long tick) {
		for (final TimeSlice slice : timeSlices) {
			if (slice.getTime() == tick) {
				return slice;
			}
		}
		return null;
	}

	public static boolean isOpenRepeat(final BarStyle style) {
		return style == BarStyle.MASTER_REPEAT_OPEN || style == BarStyle.LOCAL_REPEAT_OPEN;
	}

	private static boolean includes(final MusicalEvent event, final SystemBreak system, final int systemCount) {
		final long tick = Math.max(0, event.getStartTime());
		if (tick < system.startTick() || tick > system.endTick()) {
			return false;
		}
		final boolean endingEvent = event instanceof BarElement || event instanceof MultiBarRestEndElement;
		if (tick == system.startTick() && system.index() > 0 && endingEvent) {
			return false;
		}
		if (tick == system.endTick() && system.index() < systemCount - 1 && !endingEvent) {
			return false;
		}
		return true;
	}

	private static double contentWidth(final List<TimeSlice> slices, final double zoom) {
		double right = 0.0;
		for (final TimeSlice slice : slices) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				final MusicalEvent event = slice.getEvent(i);
				double eventRight = event.getPosition() + event.getPreferredWidth(true, zoom);
				if (event instanceof final PositionedMusicalElement positioned) {
					eventRight = Math.max(eventRight,
							positioned.getPosition() + positioned.getLyricRightExtent(true, zoom));
				}
				right = Math.max(right, eventRight);
			}
		}
		return right;
	}

}
