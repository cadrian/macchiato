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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;

/**
 * Print-time projection of Visible Boundary instructions: forced system/page
 * breaks on the top printed staff and staff-gap widths per staff/tick.
 */
final class PrintBoundaries {

	record Gap(int printedStaffIndex, long tick, double width) {
	}

	record Size(int printedStaffIndex, long tick, BoundaryStyle style, int upper, int lower) {
	}

	record Collapse(int printedStaffIndex, long tick, boolean collapsed) {
	}

	record BoundaryOffsets(int upper, int lower) {
	}

	private final Set<Long> forcedSystemTicks = new HashSet<>();
	private final Set<Long> forcedPageTicks = new HashSet<>();
	private final List<Gap> gaps = new ArrayList<>();
	private final List<Size> sizes = new ArrayList<>();
	private final List<Collapse> collapses = new ArrayList<>();
	private final Map<Long, Double> maxGapWidths = new HashMap<>();

	private PrintBoundaries() {
	}

	static PrintBoundaries inspect(final PrintView view, final double zoom) {
		final PrintBoundaries result = new PrintBoundaries();
		final List<StaffEditor> staves = view.getStaves();
		for (int staffIndex = 0; staffIndex < staves.size(); staffIndex++) {
			final StaffEditor staff = staves.get(staffIndex);
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (!(element instanceof final BoundaryElement boundaryElement)) {
					continue;
				}
				if (!boundaryElement.isPrintVisible(true)) {
					continue;
				}
				final Boundary boundary = boundaryElement.getModelElement();
				if (boundary == null) {
					continue;
				}
				final long tick = Math.max(0, boundaryElement.getStartTime());
				if (boundary.getStyle() == BoundaryStyle.GAP) {
					final double width = BoundaryElement.getGapWidthPixels(boundary.getWidth(), staff.getMusicFont(), zoom);
					result.gaps.add(new Gap(staffIndex, tick, width));
					result.maxGapWidths.merge(tick, width, Math::max);
				} else if (boundary.getStyle() == BoundaryStyle.NEW_SYSTEM && staffIndex == 0) {
					result.forcedSystemTicks.add(tick);
					if (boundary.isNewPage()) {
						result.forcedPageTicks.add(tick);
					}
				} else if (boundary.getStyle() == BoundaryStyle.NEW_SIZE
						|| boundary.getStyle() == BoundaryStyle.RESET) {
					result.sizes.add(new Size(staffIndex, tick, boundary.getStyle(), boundary.getUpper(),
							boundary.getLower()));
				} else if (boundary.getStyle() == BoundaryStyle.COLLAPSE
						|| boundary.getStyle() == BoundaryStyle.END_COLLAPSE) {
					result.collapses.add(new Collapse(staffIndex, tick,
							boundary.getStyle() == BoundaryStyle.COLLAPSE));
				}
			}
		}
		return result;
	}

	Set<Long> forcedSystemTicks() {
		return forcedSystemTicks;
	}

	Set<Long> forcedPageTicks() {
		return forcedPageTicks;
	}

	List<Gap> gaps() {
		return gaps;
	}

	Map<Long, Double> maxGapWidths() {
		return maxGapWidths;
	}

	List<Map<Integer, BoundaryOffsets>> effectiveOffsets(final List<SystemBreak> systems,
			final List<StaffEditor> staves) {
		final List<Map<Integer, BoundaryOffsets>> result = new ArrayList<>(systems.size());
		for (int i = 0; i < systems.size(); i++) {
			result.add(new HashMap<>());
		}
		for (int staffIndex = 0; staffIndex < staves.size(); staffIndex++) {
			final StaffEditor staff = staves.get(staffIndex);
			final int defaultTop = staff.getBoundaryTop();
			final int defaultBottom = staff.getBoundaryBottom();
			int activeTop = defaultTop;
			int activeBottom = defaultBottom;
			for (int systemIndex = 0; systemIndex < systems.size(); systemIndex++) {
				final SystemBreak system = systems.get(systemIndex);
				int systemTop = activeTop;
				int systemBottom = activeBottom;
				for (final Size size : sizes) {
					if (size.printedStaffIndex() != staffIndex || size.tick() < system.startTick()
							|| size.tick() >= system.endTick()) {
						continue;
					}
					if (size.style() == BoundaryStyle.RESET) {
						activeTop = defaultTop;
						activeBottom = defaultBottom;
						if (size.tick() == system.startTick()) {
							systemTop = defaultTop;
							systemBottom = defaultBottom;
						}
					} else {
						activeTop = Math.max(activeTop, size.upper());
						activeBottom = Math.max(activeBottom, size.lower());
						systemTop = Math.max(systemTop, activeTop);
						systemBottom = Math.max(systemBottom, activeBottom);
					}
				}
				result.get(systemIndex).put(staffIndex, new BoundaryOffsets(systemTop, systemBottom));
			}
		}
		return result;
	}

	List<StaffEditor> includedStaves(final List<StaffEditor> allStaves, final long endTick) {
		final List<StaffEditor> result = new ArrayList<>();
		for (int staffIndex = 0; staffIndex < allStaves.size(); staffIndex++) {
			if (!collapsedAt(staffIndex, endTick)) {
				result.add(allStaves.get(staffIndex));
			}
		}
		return result;
	}

	private boolean collapsedAt(final int staffIndex, final long tick) {
		boolean collapsed = false;
		for (final Collapse collapse : collapses) {
			if (collapse.printedStaffIndex() == staffIndex && collapse.tick() < tick) {
				collapsed = collapse.collapsed();
			}
		}
		return collapsed;
	}

	List<Gap> gapsAtTick(final long tick) {
		final List<Gap> result = new ArrayList<>();
		for (final Gap gap : gaps) {
			if (gap.tick() == tick) {
				result.add(gap);
			}
		}
		return result;
	}

}
