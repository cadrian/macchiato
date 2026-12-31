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
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import net.cadrian.macchiatogui.gui.editor.MeasureCounter;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.DurationTiming;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Staff;

/**
 * Derives printed measure intervals, numbering, forced breaks, and
 * multi-measure-rest groupings from bar lines across the printed visible
 * staves.
 */
public final class MeasureIndex {

	private record Span(long startTick, long endTick) {
	}

	private record RawMultiRest(MultiRestBar bar, long startTick, long endTick, int barCount) {
	}

	private static final class StaffScan {
		final Map<Long, Bar> explicitBars = new TreeMap<>();
		final Map<Long, Bar> closingBars = new TreeMap<>();
		final List<RawMultiRest> multiRests = new ArrayList<>();
		final TreeSet<Long> boundaries = new TreeSet<>();
	}

	private record DraftMeasure(long startTick, long endTick, Bar bar, boolean excludeFromBarCount,
			boolean forcedSystemBreak, boolean forcedPageBreak, RawMultiRest rawGroup) {
	}

	private final List<Measure> measures;
	private final List<MultiRestGroup> multiRestGroups;

	private MeasureIndex(final List<Measure> measures, final List<MultiRestGroup> multiRestGroups) {
		this.measures = List.copyOf(measures);
		this.multiRestGroups = List.copyOf(multiRestGroups);
	}

	public static MeasureIndex build(final PrintView view) {
		return build(view, view.getContext().getPageSetup().getStartingBar());
	}

	public static MeasureIndex build(final PrintView view, final int startingBar) {
		final List<StaffEditor> staves = view.getStaves();
		final PrintBoundaries boundaries = PrintBoundaries.inspect(view, view.getContext().getZoom());
		final List<StaffScan> scans = new ArrayList<>(staves.size());
		final TreeSet<Long> allBoundaries = new TreeSet<>();
		allBoundaries.add(0L);
		for (final StaffEditor staff : staves) {
			final StaffScan scan = scan(staff);
			scans.add(scan);
			allBoundaries.addAll(scan.boundaries);
		}

		final List<Long> ticks = new ArrayList<>(allBoundaries);
		final List<DraftMeasure> drafts = new ArrayList<>();
		for (int i = 0; i + 1 < ticks.size(); i++) {
			final long start = ticks.get(i);
			final long end = ticks.get(i + 1);
			if (end <= start) {
				continue;
			}
			final RawMultiRest rawGroup = findGroup(scans, start, end);
			Bar bar = representativeBar(scans, end);
			if (bar == null && rawGroup != null) {
				bar = rawGroup.bar();
			}
			final boolean exclude = bar != null && bar.isExcludeFromBarCount();
			final boolean forced = forcedSystemBreak(scans, start, end)
					|| boundaries.forcedSystemTicks().contains(end);
			final boolean forcedPage = boundaries.forcedPageTicks().contains(start);
			drafts.add(new DraftMeasure(start, end, bar, exclude, forced, forcedPage, rawGroup));
		}

		final List<RawMultiRest> rawGroups = collectGroups(scans);
		final Map<RawMultiRest, MultiRestGroup> groupByRaw = new IdentityHashMap<>();
		final List<MultiRestGroup> groups = new ArrayList<>();
		int groupId = 0;
		for (final RawMultiRest raw : rawGroups) {
			int first = -1;
			int count = 0;
			for (int i = 0; i < drafts.size(); i++) {
				if (drafts.get(i).rawGroup() == raw) {
					if (first < 0) {
						first = i;
					}
					count++;
				}
			}
			if (count > 0) {
				final MultiRestGroup group = new MultiRestGroup(groupId++, raw.startTick(), raw.endTick(), raw.bar(),
						first, count);
				groups.add(group);
				groupByRaw.put(raw, group);
			}
		}

		final TreeMap<Long, TimeSignature> timeSignatures = collectTimeSignatures(staves);
		final MeasureCounter counter = new MeasureCounter(startingBar);
		final List<Measure> measures = new ArrayList<>(drafts.size());
		for (int i = 0; i < drafts.size(); i++) {
			final DraftMeasure draft = drafts.get(i);
			final TimeSignature timeSignature = timeSignatures.floorEntry(draft.startTick()) == null
					? new TimeSignature()
					: timeSignatures.floorEntry(draft.startTick()).getValue();
			final boolean partial = !timeSignatures.isEmpty() && draft.startTick() > 0
					&& draft.endTick() - draft.startTick() < DurationTiming.fullBarTicks(timeSignature);
			final int number = counter.allocate(draft.excludeFromBarCount() || partial);
			final MultiRestGroup group = draft.rawGroup() == null ? null : groupByRaw.get(draft.rawGroup());
			measures.add(new Measure(i, draft.startTick(), draft.endTick(), draft.bar(), number,
					draft.excludeFromBarCount(), draft.forcedSystemBreak(), draft.forcedPageBreak(), group));
		}
		return new MeasureIndex(measures, groups);
	}

	public List<Measure> getMeasures() {
		return measures;
	}

	public List<MultiRestGroup> getMultiRestGroups() {
		return multiRestGroups;
	}

	private static TreeMap<Long, TimeSignature> collectTimeSignatures(final List<StaffEditor> staves) {
		final TreeMap<Long, TimeSignature> result = new TreeMap<>();
		for (final StaffEditor staff : staves) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (element instanceof final TimeSignatureElement timeElement
						&& timeElement.getModelElement() != null) {
					result.put(Math.max(0, timeElement.getStartTime()), timeElement.getModelElement());
				}
			}
		}
		return result;
	}

	private static StaffScan scan(final StaffEditor staff) {
		final StaffScan result = new StaffScan();
		result.boundaries.add(0L);
		final Staff modelStaff = staff.getModelStaff();
		final Bar closingBar = modelStaff == null ? null : modelStaff.getClosingBar();
		boolean collapsed = false;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final MusicalElement element = staff.getElement(i);
			if (element instanceof final BoundaryElement boundaryElement) {
				if (boundaryElement.isPrintVisible(true) && boundaryElement.getModelElement() != null) {
					switch (boundaryElement.getModelElement().getStyle()) {
					case COLLAPSE -> collapsed = true;
					case END_COLLAPSE -> collapsed = false;
					default -> {
					}
					}
				}
				continue;
			}
			if (collapsed) {
				continue;
			}
			if (element instanceof final BarElement barElement) {
				final long tick = Math.max(0, barElement.getStartTime());
				result.boundaries.add(tick);
				final Bar bar = barElement.getModelElement();
				if (bar == null) {
					continue;
				}
				if (bar == closingBar) {
					result.closingBars.putIfAbsent(tick, bar);
				} else if (modelStaff != null && modelStaff.indexOf(bar) < 0) {
					// synthetic start bar
				} else {
					result.explicitBars.put(tick, bar);
				}
			} else if (element instanceof final MultiBarRestStartElement multiRestElement) {
				final MultiRestBar bar = multiRestElement.getModelElement();
				if (bar == null) {
					continue;
				}
				final long start = Math.max(0, multiRestElement.getStartTime());
				final long duration = multiRestElement.getDuration();
				final int count = Math.max(1, bar.getBarCount());
				result.boundaries.add(start);
				if (duration > 0) {
					final long end = start + duration;
					result.boundaries.add(end);
					for (int b = 1; b < count; b++) {
						result.boundaries.add(start + duration * b / count);
					}
					result.multiRests.add(new RawMultiRest(bar, start, end, count));
				}
			}
		}
		return result;
	}

	private static Bar representativeBar(final List<StaffScan> scans, final long endTick) {
		for (final StaffScan scan : scans) {
			final Bar bar = scan.explicitBars.get(endTick);
			if (bar != null) {
				return bar;
			}
		}
		for (final StaffScan scan : scans) {
			final Bar bar = scan.closingBars.get(endTick);
			if (bar != null) {
				return bar;
			}
		}
		return null;
	}

	private static boolean forcedSystemBreak(final List<StaffScan> scans, final long startTick, final long endTick) {
		if (scans.isEmpty()) {
			return false;
		}
		final StaffScan top = scans.get(0);
		final Bar topBar = top.explicitBars.get(endTick);
		if (topBar != null) {
			return topBar.isSysBreak();
		}
		for (final RawMultiRest raw : top.multiRests) {
			if (startTick >= raw.startTick() && endTick <= raw.endTick() && endTick == raw.endTick()) {
				return raw.bar().isSysBreak();
			}
		}
		return false;
	}

	private static RawMultiRest findGroup(final List<StaffScan> scans, final long startTick, final long endTick) {
		for (final StaffScan scan : scans) {
			for (final RawMultiRest raw : scan.multiRests) {
				if (startTick >= raw.startTick() && endTick <= raw.endTick()) {
					return raw;
				}
			}
		}
		return null;
	}

	private static List<RawMultiRest> collectGroups(final List<StaffScan> scans) {
		final Map<Span, RawMultiRest> result = new LinkedHashMap<>();
		for (final StaffScan scan : scans) {
			for (final RawMultiRest raw : scan.multiRests) {
				result.putIfAbsent(new Span(raw.startTick(), raw.endTick()), raw);
			}
		}
		final List<RawMultiRest> groups = new ArrayList<>(result.values());
		groups.sort(Comparator.comparingLong(RawMultiRest::startTick).thenComparingLong(RawMultiRest::endTick));
		return groups;
	}

}
