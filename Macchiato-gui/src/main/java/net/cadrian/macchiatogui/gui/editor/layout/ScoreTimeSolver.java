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
package net.cadrian.macchiatogui.gui.editor.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.StaffGrouping;
import net.cadrian.macchiatogui.gui.editor.constraint.ConstraintsSolver;
import net.cadrian.macchiatogui.gui.editor.constraint.MusicalEventsConstraintsSolver;
import net.cadrian.macchiatogui.gui.editor.constraint.TimeSlicesConstraintsSolver;

/**
 * Reusable time-slice construction and constraint solving for a set of staves.
 * Used by the editor {@link ScoreLayout} and print pagination.
 */
public final class ScoreTimeSolver {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreTimeSolver.class);

	private static final int SLICE_SOLVER_MAX_ITERATIONS = 200;
	private static final int OUTER_SOLVER_MARGIN = 1;

	private final List<StaffEditor> staves;
	private final boolean viewerMode;
	private final double zoom;
	private final Map<Long, TimeSlice> timeMap;
	private final StaffGrouping grouping;

	public ScoreTimeSolver(final List<StaffEditor> staves, final boolean viewerMode, final double zoom) {
		this.staves = staves;
		this.viewerMode = viewerMode;
		this.zoom = zoom;
		timeMap = buildTimeMap(staves, viewerMode, zoom);
		grouping = StaffGrouping.compute(staves);
	}

	public List<TimeSlice> getTimeSlices() {
		return new ArrayList<>(timeMap.values());
	}

	public Map<Long, TimeSlice> getTimeMap() {
		return timeMap;
	}

	public StaffGrouping getGrouping() {
		return grouping;
	}

	/**
	 * Left indent (pixels) reserved for the brace/bracket symbol columns.
	 */
	public double getGroupIndent() {
		if (staves.isEmpty()) {
			return 0;
		}
		final double pps = EditorUtils.getPixelsPerStaffSpace(staves.get(0).getMusicFont(), zoom);
		return grouping.getMaxColumn() * ScoreLayout.GROUP_COLUMN_WIDTH * pps;
	}

	/**
	 * Solve natural horizontal positions for all time slices starting at startx.
	 */
	public List<TimeSlice> solve(final int startx, final int starty) {
		final List<TimeSlice> timeSlices = new ArrayList<>(timeMap.values());
		if (timeSlices.isEmpty()) {
			return timeSlices;
		}
		final double origin = startx + StaffEditor.LEFT_MARGIN_FACTOR * zoom + getGroupIndent();
		return solveSlices(timeSlices, origin, viewerMode, zoom);
	}

	/**
	 * Solve a caller-provided list of time slices, beginning at startX with no
	 * additional indentation. Used for per-system print layout and full-score
	 * solving.
	 */
	public static List<TimeSlice> solveSlices(final List<TimeSlice> timeSlices, final double startX,
			final boolean viewerMode, final double zoom) {
		final int nt = timeSlices.size();
		if (nt == 0) {
			return timeSlices;
		}

		setMinPositions(startX, timeSlices);

		final List<MusicalEventsConstraintsSolver> musicalEventsSolvers = new ArrayList<>(nt);
		final List<TimeSlicesConstraintsSolver> timeSlicesSolvers = new ArrayList<>(nt);
		for (final TimeSlice slice : timeSlices) {
			musicalEventsSolvers.add(new MusicalEventsConstraintsSolver(slice, viewerMode, zoom));
			timeSlicesSolvers.add(new TimeSlicesConstraintsSolver(slice, viewerMode, zoom));
		}

		int changedIndex = 0;
		int outerIteration = 0;
		do {
			boolean anyChange = false;
			final int init = changedIndex;
			changedIndex = nt;
			outerIteration++;

			// Intra-slice constraints. Can be performed in any order
			// (even parallelized, if useful, but the number of events per slice is not big)
			for (int t = nt - 1; t >= init; t--) {
				final TimeSlice slice = timeSlices.get(t);
				boolean changed = false;
				final double w0 = slice.computeMaxWidth();

				final MusicalEventsConstraintsSolver musicalEventsSolver = musicalEventsSolvers.get(t);
				musicalEventsSolver.reset();
				changed = solveSlice(musicalEventsSolver, "musicalEventsSolver", t, slice.getTime());

				if (changed) {
					final double w = slice.computeMaxWidth();
					if (w != w0) {
						changedIndex = t;
						anyChange = true;
					}
				}
			}

			// Inter-slice constraints.
			// Must be performed in order as they propagate left to right.
			// Optimize as much as possible as the number of constraints can be quite big.
			final int max = changedIndex;
			for (int t = init; t < max; t++) {
				final TimeSlice slice = timeSlices.get(t);
				boolean changed = false;

				final TimeSlicesConstraintsSolver timeSlicesSolver = timeSlicesSolvers.get(t);
				timeSlicesSolver.reset();
				changed = solveSlice(timeSlicesSolver, "timeSlicesSolver", t, slice.getTime());

				if (changed && changedIndex > t) {
					changedIndex = t;
					anyChange = true;
				}
			}
			if (!anyChange) {
				break;
			}
			if (outerIteration >= maxOuterIterations(nt)) {
				LOGGER.warn("BAILING OUT (ScoreLayout.solve, {} time slices) after {} outer iterations to avoid a full freeze",
						nt, outerIteration);
				break;
			}
		} while (changedIndex < nt);

		return timeSlices;
	}

	private static boolean solveSlice(final ConstraintsSolver<?> solver, final String solverName, final int sliceIndex,
			final long time) {
		boolean changed = false;
		int iteration = 0;
		while (solver.solve()) {
			changed = true;
			iteration++;
			if (iteration >= SLICE_SOLVER_MAX_ITERATIONS) {
				LOGGER.warn(
						"BAILING OUT ({}, slice t={}, time={}) after {} iterations to avoid a full freeze",
						solverName, sliceIndex, time, iteration);
				break;
			}
		}
		return changed;
	}

	private static int maxOuterIterations(final int timeSliceCount) {
		return timeSliceCount + OUTER_SOLVER_MARGIN;
	}

	private static void setMinPositions(final double startX, final List<TimeSlice> timeSlices) {
		double x = startX;
		for (final TimeSlice slice : timeSlices) {
			slice.setPosition(x);
			x += slice.computeMinWidth();
		}
	}

	/**
	 * Add start-of-system events to a time map before solving. They are prepended
	 * to the slice at {@code time} so the normal intra-slice constraints account
	 * for their width and for the first measure events' left overhang (accidentals,
	 * lyrics, etc.).
	 */
	public static void addStartEvents(final Map<Long, TimeSlice> timeMap, final long time,
			final boolean viewerMode, final double zoom, final List<MusicalEvent> events) {
		if (events.isEmpty()) {
			return;
		}
		final TimeSlice slice = timeMap.computeIfAbsent(time, t -> new TimeSlice(t, viewerMode, zoom));
		slice.addEventsFirst(events);
	}

	private static Map<Long, TimeSlice> buildTimeMap(final List<StaffEditor> staves, final boolean viewerMode,
			final double zoom) {
		return buildTimeMap(staves, viewerMode, zoom, event -> true);
	}

	/**
	 * Build time slices from the events accepted by include, preserving the
	 * same-staff next relationships between consecutive source elements.
	 */
	public static Map<Long, TimeSlice> buildTimeMap(final List<StaffEditor> staves, final boolean viewerMode,
			final double zoom, final Predicate<MusicalEvent> include) {
		final Map<Long, TimeSlice> result = new TreeMap<>(); // sorted by time
		for (final StaffEditor staff : staves) {
			Long lastTime = null;
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				for (final MusicalEvent event : staff.getElement(e).getElementsToDraw()) {
					if (!include.test(event)) {
						continue;
					}
					final long time = event.getStartTime();
					final TimeSlice slice = result.computeIfAbsent(time, t -> new TimeSlice(t, viewerMode, zoom));
					slice.addEvent(event);
					if (lastTime == null) {
						lastTime = time;
					} else if (time > lastTime) {
						result.get(lastTime).addNext(slice);
						lastTime = time;
					}
				}
			}
		}
		return result;
	}

}
