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
package net.cadrian.macchiatogui.gui.editor.constraint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;

class TimeSlicesConstraintLayout implements Constraint<TimeSlice> {

	/** Minimum position growth treated as a real move; keeps monotonic convergence. */
	private static final double MONOTONIC_SPACING_EPSILON = 0.5;

	private final ConstraintNode<TimeSlice> current;
	private final ConstraintNode<TimeSlice> next;
	private final Map<StaffEditor, List<MusicalEvent>> currentElementsPerStaff = new HashMap<>();
	private final Map<StaffEditor, List<MusicalEvent>> nextElementsPerStaff = new HashMap<>();
	private final Set<StaffEditor> staves = new HashSet<>();

	private final boolean viewerMode;
	private final double zoom;

	TimeSlicesConstraintLayout(final ConstraintNode<TimeSlice> current, final ConstraintNode<TimeSlice> next,
			final boolean viewerMode, final double zoom) {
		this.current = current;
		this.next = next;
		this.viewerMode = viewerMode;
		this.zoom = zoom;

		fillElementsPerStaff(currentElementsPerStaff, current.getObject());
		fillElementsPerStaff(nextElementsPerStaff, next.getObject());

		staves.addAll(currentElementsPerStaff.keySet());
		staves.addAll(nextElementsPerStaff.keySet());
	}

	private static void fillElementsPerStaff(final Map<StaffEditor, List<MusicalEvent>> elementsPerStaff,
			final TimeSlice slice) {
		final int ne = slice.getEventsCount();
		for (int e = 0; e < ne; e++) {
			final MusicalEvent event = slice.getEvent(e);
			elementsPerStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>()).add(event);
		}
	}

	@Override
	public boolean solve() {
		final boolean result;

		final TimeSlice currentTimeSlice = current.getObject();
		final double currentPositionDelta = current.getPosition() - currentTimeSlice.getPosition();
		final TimeSlice nextTimeSlice = next.getObject();
		final double nextPositionDelta = next.getPosition() - nextTimeSlice.getPosition();

		double hardNextPosition = -1;
		double softNextPosition = -1;

		for (final StaffEditor staff1 : staves) {
			final List<MusicalEvent> currentEvents1 = currentElementsPerStaff.get(staff1);
			final List<MusicalEvent> nextEvents1 = nextElementsPerStaff.get(staff1);
			if (currentEvents1 != null && nextEvents1 != null) {
				double maxCurrentPosition1 = 0;
				for (final MusicalEvent event : currentEvents1) {
					maxCurrentPosition1 = Math.max(maxCurrentPosition1,
							event.getPosition() + rightExtent(event) - currentPositionDelta);
				}
				double minNextPosition1 = Double.MAX_VALUE;
				double nextOverhang1 = 0;
				for (final MusicalEvent event : nextEvents1) {
					minNextPosition1 = Math.min(minNextPosition1,
							event.getPosition() - nextPositionDelta - leftOverhang(event));
					nextOverhang1 = Math.max(nextOverhang1, leftOverhang(event));
				}

				for (final StaffEditor staff2 : staves) {
					if (staff1.equals(staff2)) {
						// Same staff, hard constraint
						if (minNextPosition1 < maxCurrentPosition1) {
							hardNextPosition = Math.max(hardNextPosition, maxCurrentPosition1 + nextOverhang1);
						}
					} else {
						final List<MusicalEvent> currentEvents2 = currentElementsPerStaff.get(staff2);
						final List<MusicalEvent> nextEvents2 = nextElementsPerStaff.get(staff2);
						if (currentEvents2 != null && nextEvents2 != null) {
							// Different staff, soft constraint
							double maxCurrentPosition2 = 0;
							for (final MusicalEvent event : currentEvents2) {
								maxCurrentPosition2 = Math.max(maxCurrentPosition2,
										event.getPosition() + rightExtent(event) - currentPositionDelta);
							}
							double minNextPosition2 = Double.MAX_VALUE;
							double nextOverhang2 = 0;
							for (final MusicalEvent event : nextEvents2) {
								minNextPosition2 = Math.min(minNextPosition2,
										event.getPosition() - nextPositionDelta - leftOverhang(event));
								nextOverhang2 = Math.max(nextOverhang2, leftOverhang(event));
							}

							if (minNextPosition2 < maxCurrentPosition2) {
								softNextPosition = Math.max(softNextPosition,
										maxCurrentPosition2 + nextOverhang2);
							}
						}
					}
				}
			}
		}

		if (hardNextPosition < 0) {
			if (softNextPosition < 0) {
				result = false;
			} else {
				result = setNextSlicePosition(softNextPosition + nextPositionDelta);
			}
		} else if (softNextPosition < 0) {
			result = setNextSlicePosition(hardNextPosition + nextPositionDelta);
		} else if (hardNextPosition < softNextPosition) {
			result = setNextSlicePosition(hardNextPosition + nextPositionDelta);
		} else {
			result = setNextSlicePosition(softNextPosition + nextPositionDelta);
		}

		return result;
	}

	private double rightExtent(final MusicalEvent event) {
		double result = event.getPreferredWidth(viewerMode, zoom);
		if (event instanceof final PositionedMusicalElement positioned) {
			result = Math.max(result, positioned.getLyricRightExtent(viewerMode, zoom));
		}
		return result;
	}

	private double leftOverhang(final MusicalEvent event) {
		if (event instanceof final PositionedMusicalElement positioned) {
			double result = Math.max(0, -positioned.getLyricLeftExtent(viewerMode, zoom));
			return Math.max(result, positioned.getLeftOverhang(viewerMode, zoom));
		}
		return 0;
	}

	private boolean setNextSlicePosition(final double nextPosition) {
		// Avoid rounding problems, and never shrink a previously-computed
		// position — only grow it, exactly like the hard constraint. The soft
		// constraint used to be allowed to shrink (allowShrink=true), which let
		// it fight with the hard constraint across iterations and oscillate
		// forever on multi-staff scores with uneven content density (e.g. a
		// grand staff where one staff is busy and another sparse at the same
		// time slice) — see design.md.
		if (nextPosition - next.getPosition() > MONOTONIC_SPACING_EPSILON) {
			next.setPosition(nextPosition);
			return true;
		}
		return false;
	}

}
