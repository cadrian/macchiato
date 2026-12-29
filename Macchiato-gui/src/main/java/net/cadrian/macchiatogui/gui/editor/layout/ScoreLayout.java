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

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.ScoreEditorBarsHeader;
import net.cadrian.macchiatogui.gui.editor.ScoreEditorStavesHeader;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.StaffGrouping;
import net.cadrian.macchiatogui.gui.editor.constraint.ConstraintsSolver;
import net.cadrian.macchiatogui.gui.editor.constraint.MusicalEventsConstraintsSolver;
import net.cadrian.macchiatogui.gui.editor.constraint.TimeSlicesConstraintsSolver;

public class ScoreLayout {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreLayout.class);

	public static final double GROUP_COLUMN_WIDTH = 2.3; // staff spaces per symbol column

	private static final int SLICE_SOLVER_MAX_ITERATIONS = 200;
	private static final int OUTER_SOLVER_MARGIN = 1;

	private final ScoreEditor scoreEditor;
	private final ScoreEditorBarsHeader barsHeader;
	private final ScoreEditorStavesHeader stavesHeader;
	private final List<StaffEditor> staves;
	private final boolean viewerMode;
	private final double zoom;
	private final Map<Long, TimeSlice> timeMap;
	private final StaffGrouping grouping;

	public ScoreLayout(final ScoreEditor scoreEditor, final ScoreEditorBarsHeader barsHeader,
			final ScoreEditorStavesHeader stavesHeader, final List<StaffEditor> staves, final boolean viewerMode,
			final double zoom) {
		this.scoreEditor = scoreEditor;
		this.barsHeader = barsHeader;
		this.stavesHeader = stavesHeader;
		this.staves = staves;
		this.viewerMode = viewerMode;
		this.zoom = zoom;
		timeMap = buildTimeMap(staves, viewerMode, zoom);
		grouping = StaffGrouping.compute(staves);
	}

	/**
	 * Left indent (pixels) reserved for the brace/bracket symbol columns.
	 */
	public double getGroupIndent() {
		if (staves.isEmpty()) {
			return 0;
		}
		final double pps = EditorUtils.getPixelsPerStaffSpace(staves.get(0).getMusicFont(), zoom);
		return grouping.getMaxColumn() * GROUP_COLUMN_WIDTH * pps;
	}

	public StaffGrouping getGrouping() {
		return grouping;
	}

	/**
	 * Basic layout
	 *
	 * @param startx
	 * @param starty
	 */
	public List<TimeSlice> solve(final int startx, final int starty) {
		final List<TimeSlice> timeSlices = new ArrayList<>(timeMap.values());
		final int nt = timeSlices.size();
		if (nt == 0) {
			invalidateClefKeyCaches();
			return timeSlices;
		}

		setMinSlicePositions(startx, timeSlices);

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

		invalidateClefKeyCaches();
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

	/**
	 * Apply the computed bar-line positions to the header. This mutates UI state
	 * and must run on the event dispatch thread.
	 */
	public void apply(final List<TimeSlice> timeSlices) {
		barsHeader.setTimeSlices(timeSlices);
	}

	private void invalidateClefKeyCaches() {
		for (final StaffEditor staff : staves) {
			staff.invalidateClefKeyCache();
		}
	}

	/**
	 * Height for a staff, derived from the vertical boundaries declared in the
	 * source file's StaffProperties (BoundaryTop / BoundaryBottom), so that content
	 * extending above/below the 5-line staff (ledger lines, tall beam groups, etc.)
	 * isn't clipped. Falls back to a fixed minimum when a staff doesn't declare
	 * boundaries at all (both 0 — e.g. minimal/hand-written test files), so those
	 * don't collapse to zero height.
	 */
	private int computeStaffHeight(final StaffEditor staff) {
		final int boundaryTop = staff.getBoundaryTop();
		final int boundaryBottom = staff.getBoundaryBottom();
		final int fallback = (int) (2 * zoom + .5);
		final double lyricsHeight = staff.getLyricsTopExtraHeight(zoom) + staff.getLyricsBottomExtraHeight(zoom);
		if (boundaryTop == 0 && boundaryBottom == 0) {
			return (int) Math.max(fallback, fallback + lyricsHeight + .5);
		}
		final double declaredHeight = EditorUtils.getPosition(boundaryTop + boundaryBottom, staff.getMusicFont(), zoom);
		return (int) Math.max(fallback, declaredHeight + lyricsHeight + .5);
	}

	private void setMinSlicePositions(final int startx, final List<TimeSlice> timeSlices) {
		double x = startx + StaffEditor.LEFT_MARGIN_FACTOR * zoom + getGroupIndent();
		for (final TimeSlice slice : timeSlices) {
			slice.setPosition(x);
			x += slice.computeMinWidth();
		}
	}

	public void setSizes(final int startx, final int starty) {
		// At this step, set staves and editor preferred size before going on
		// For now, this also sets their width (will be changed later)

		int preferredWidth = 0;
		int preferredHeight = 0;
		double staffHeaderWidth = 0;
		final int x = 0;

		final double groupIndent = getGroupIndent();
		for (final StaffEditor staff : staves) {
			staff.setGroupIndent(groupIndent);
		}

		final List<StaffEditor> layeredStaves = new ArrayList<>();
		final int n = staves.size();
		for (int i = 0; i < n; i++) {
			final StaffEditor staff = staves.get(i);
			final int ne = staff.getElementsCount();
			if (ne > 0) {
				for (final MusicalEvent event : staff.getElement(ne - 1).getElementsToDraw()) {
					final int pw = (int) (event.getPosition() + event.getPreferredWidth(viewerMode, zoom) + .5);
					staff.setX(x);
					staff.setWidth(pw);

					preferredWidth = Math.max(preferredWidth, pw);
					if (staff.isLayeredWithNext()) {
						layeredStaves.add(staff);
					} else if (layeredStaves.isEmpty()) {
						final int sh = computeStaffHeight(staff);
						staff.setY(preferredHeight);
						staff.setHeight(sh);
						preferredHeight += sh;
					} else {
						layeredStaves.add(staff);
						preferredHeight = reconcileLayeredStavesSize(preferredHeight, layeredStaves);
					}
				}
			}
		}

		// Labels: every labeled staff keeps its own label on its own vertical
		// center. When a brace or bracket group has exactly one label, that
		// single label is centered on the whole group instead.
		final boolean[] hasLabel = new boolean[n];
		for (int i = 0; i < n; i++) {
			final StaffEditor staff = staves.get(i);
			hasLabel[i] = staff.getLabel() != null || staff.getLabelAbbr() != null;
			staff.setLabelYOverride(null);
		}
		final Double[] labelOverrides = new Double[n];
		final double[] labelSpans = new double[n];
		for (final StaffGrouping.Group group : allLabelGroups()) {
			int labeledIndex = -1;
			int labeledCount = 0;
			for (int k = group.firstStaff(); k <= group.lastStaff(); k++) {
				if (hasLabel[k]) {
					labeledCount++;
					labeledIndex = k;
				}
			}
			if (labeledCount != 1) {
				continue;
			}
			double top = Double.MAX_VALUE;
			double bottom = Double.NEGATIVE_INFINITY;
			for (int k = group.firstStaff(); k <= group.lastStaff(); k++) {
				final StaffEditor member = staves.get(k);
				top = Math.min(top, member.getStaffTopY());
				bottom = Math.max(bottom, member.getStaffBottomY());
			}
			final double span = bottom - top;
			if (labelOverrides[labeledIndex] == null || span > labelSpans[labeledIndex]) {
				labelOverrides[labeledIndex] = (top + bottom) / 2.0;
				labelSpans[labeledIndex] = span;
			}
		}
		for (int i = 0; i < n; i++) {
			final StaffEditor staff = staves.get(i);
			staff.setLabelYOverride(labelOverrides[i]);
			final double headerWidth = stavesHeader.setLabel(i, staff, starty, zoom);
			if (headerWidth > staffHeaderWidth) {
				staffHeaderWidth = headerWidth;
			}
		}

		barsHeader.setPreferredSize(new Dimension(preferredWidth, (int) zoom));
		stavesHeader.setPreferredSize(new Dimension((int) staffHeaderWidth, preferredHeight));
		scoreEditor.setPreferredSize(new Dimension(preferredWidth, preferredHeight));
	}

	private List<StaffGrouping.Group> allLabelGroups() {
		final List<StaffGrouping.Group> result = new ArrayList<>(grouping.getBraceGroups());
		result.addAll(grouping.getBracketGroups());
		return result;
	}

	public int reconcileLayeredStavesSize(final int preferredHeight, final List<StaffEditor> layeredStaves) {
		int top = 0;
		int prefHeight = 0;
		for (final StaffEditor staff : layeredStaves) {
			final int boundaryTop = staff.getBoundaryTop();
			top = Math.max(boundaryTop == 0 ? (int) (zoom + .5) : boundaryTop, top);
			final int sh = computeStaffHeight(staff);
			staff.setHeight(sh);
			prefHeight = Math.max(sh, prefHeight);
		}
		for (final StaffEditor staff : layeredStaves) {
			final double declaredHeight = EditorUtils.getPosition(top - staff.getBoundaryTop(), staff.getMusicFont(),
					zoom);
			staff.setY(preferredHeight + declaredHeight);
		}
		layeredStaves.clear();
		return preferredHeight + prefHeight;
	}

	private static Map<Long, TimeSlice> buildTimeMap(final List<StaffEditor> staves, final boolean viewerMode,
			final double zoom) {
		final Map<Long, TimeSlice> result = new TreeMap<>(); // sorted by time
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				for (final MusicalEvent event : staff.getElement(e).getElementsToDraw()) {
					result.computeIfAbsent(event.getStartTime(), t -> new TimeSlice(t, viewerMode, zoom))
							.addEvent(event);
				}
			}
			for (int e = 0; e < ne - 1; e++) {
				final MusicalEvent me1 = staff.getElement(e);
				final MusicalEvent me2 = staff.getElement(e + 1);
				for (final MusicalEvent event1 : me1.getElementsToDraw()) {
					for (final MusicalEvent event2 : me2.getElementsToDraw()) {
						final long t1 = event1.getStartTime();
						final long t2 = event2.getStartTime();
						if (t1 < t2) {
							result.get(t1).addNext(result.get(t2));
						}
					}
				}
			}
		}
		return result;
	}
}
