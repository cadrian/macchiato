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

import java.awt.Font;
import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.MusicalElementsGroup;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreTimeSolver;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;

/**
 * Breaks printed measures into systems using natural width solving, forced
 * breaks, page width, and beam-group guards; then applies horizontal
 * justification and records system-start state and cross-system arcs.
 */
public final class SystemBreaker {

	private static final Logger LOGGER = LoggerFactory.getLogger(SystemBreaker.class);
	private static final double EPSILON = 0.5;

	private record GroupSpan(double right) {
	}

	public record Result(List<SystemBreak> systems, List<CrossSystemArc> crossSystemArcs, double availableWidth,
			double indent, double labelIndent, double groupIndent) {

		public Result {
			systems = List.copyOf(systems);
			crossSystemArcs = List.copyOf(crossSystemArcs);
		}
	}

	private SystemBreaker() {
		// utility class
	}

	public static Result breakSystems(final PrintView view, final MeasureIndex measureIndex,
			final PrintSettings settings) {
		final List<Measure> measures = measureIndex.getMeasures();
		final double zoom = settings.getStaffZoom();
		final ScoreTimeSolver solver = new ScoreTimeSolver(view.getStaves(), true, zoom);
		solver.solve(0, 0);
		final PrintBoundaries boundaries = PrintBoundaries.inspect(view, zoom);
		final double[] naturalWidths = computeNaturalWidths(view, measureIndex, zoom, boundaries);

		final double groupIndent = solver.getGroupIndent();
		final double labelIndent = computeLabelIndent(view, settings, zoom);
		final double indent = StaffEditor.LEFT_MARGIN_FACTOR * zoom + groupIndent + labelIndent;
		final double availableWidth = Math.max(0.0, settings.getContentBox(1).width() - indent);
		final double[] startReserves = computeStartReserves(view, measures, zoom);
		final double[] breakReserves = new double[startReserves.length];
		for (int i = 0; i < startReserves.length; i++) {
			breakReserves[i] = startReserves[i] > SystemStartElements.startGap(zoom) + EPSILON
					? startReserves[i] + zoom * 0.5
					: startReserves[i];
		}

		final Set<Long> forbiddenBreakTicks = beamForbiddenBreakTicks(view.getStaves(), measures);
		final List<int[]> ranges = breakRanges(measures, naturalWidths, breakReserves, availableWidth,
				forbiddenBreakTicks);

		final List<SystemBreak> systems = new ArrayList<>(ranges.size());
		for (int s = 0; s < ranges.size(); s++) {
			final int first = ranges.get(s)[0];
			final int last = ranges.get(s)[1];
			final boolean isLast = s == ranges.size() - 1;
			final boolean stretch = !isLast || settings.getPageSetup().isExtendLastSystem();
			final List<Measure> systemMeasures = measures.subList(first, last + 1);
			final List<Double> natural = new ArrayList<>(systemMeasures.size());
			double naturalMeasureWidth = 0.0;
			for (int i = first; i <= last; i++) {
				natural.add(naturalWidths[i]);
				naturalMeasureWidth += naturalWidths[i];
			}
			final double naturalWidth = naturalMeasureWidth + startReserves[first];
			final List<Double> finalWidths = new ArrayList<>(systemMeasures.size());
			double finalWidth = naturalWidth;
			if (stretch && naturalWidth < availableWidth) {
				final double[] extra = HorizontalJustifier.distribute(availableWidth - naturalWidth,
						systemMeasures.size());
				for (int i = 0; i < systemMeasures.size(); i++) {
					finalWidths.add(natural.get(i) + extra[i]);
				}
				finalWidth = availableWidth;
			} else {
				finalWidths.addAll(natural);
			}
			if (naturalWidth > availableWidth + EPSILON) {
				LOGGER.warn("Printed system {} exceeds available width: {} > {}", s, naturalWidth, availableWidth);
			}
			final SystemStartState startState = computeStartState(view, measures.get(first).startTick(), s == 0);
			systems.add(new SystemBreak(s, first, last, measures.get(first).startTick(), measures.get(last).endTick(),
					systemMeasures, natural, finalWidths, naturalWidth, finalWidth, !stretch, startState,
					measures.get(first).forcedPageBreak()));
		}

		final List<CrossSystemArc> crossArcs = collectCrossSystemArcs(view, systems);
		return new Result(systems, crossArcs, availableWidth, indent, labelIndent, groupIndent);
	}

	private static List<int[]> breakRanges(final List<Measure> measures, final double[] widths,
			final double[] startReserves, final double availableWidth, final Set<Long> forbiddenBreakTicks) {
		final List<int[]> result = new ArrayList<>();
		if (measures.isEmpty()) {
			return result;
		}
		int start = 0;
		double currentWidth = 0.0;
		for (int i = 0; i < measures.size(); i++) {
			if (i > start) {
				final boolean forced = measures.get(i - 1).forcedSystemBreak();
				final double widthIfAdded = startReserves[start] + currentWidth + widths[i];
				final boolean overflow = widthIfAdded > availableWidth + EPSILON;
				final boolean beamBlocked = forbiddenBreakTicks.contains(measures.get(i).startTick());
				final boolean breakHere = forced || (overflow && !beamBlocked);
				if (overflow && beamBlocked && !forced) {
					LOGGER.warn("Keeping measure {} in system {}: beam group spans system boundary at tick {}",
							i, result.size(), measures.get(i).startTick());
				}
				if (breakHere) {
					result.add(new int[] { start, i - 1 });
					start = i;
					currentWidth = 0.0;
				}
			}
			if (i == start && startReserves[start] + widths[i] > availableWidth + EPSILON) {
				LOGGER.warn("Single printed measure {} exceeds available width: {} > {}", i,
						startReserves[start] + widths[i], availableWidth);
			}
			currentWidth += widths[i];
		}
		result.add(new int[] { start, measures.size() - 1 });
		return result;
	}

	private static double[] computeStartReserves(final PrintView view, final List<Measure> measures,
			final double zoom) {
		final double[] result = new double[measures.size()];
		for (int i = 0; i < measures.size(); i++) {
			final SystemStartState state = computeStartState(view, measures.get(i).startTick(), i == 0);
			result[i] = SystemStartElements.build(view.getStaves(), state, measures.get(i).startTick(), zoom, null)
					.maxWidth();
		}
		return result;
	}

	private static double[] computeNaturalWidths(final PrintView view, final MeasureIndex index,
			final double zoom, final PrintBoundaries boundaries) {
		final Map<Long, Double> barRight = new HashMap<>();
		final Map<Long, Double> barLeft = new HashMap<>();
		final Map<MultiRestBar, GroupSpan> groupSpans = new IdentityHashMap<>();
		for (final StaffEditor staff : view.getStaves()) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (element instanceof final BarElement barElement) {
					final long tick = Math.max(0, barElement.getStartTime());
					final double left = barElement.getPosition();
					final double right = left + barElement.getPreferredWidth(true, zoom);
					barLeft.merge(tick, left, Math::min);
					barRight.merge(tick, right, Math::max);
				} else if (element instanceof final MultiBarRestStartElement multiRestElement) {
					final MultiRestBar bar = multiRestElement.getModelElement();
					if (bar == null) {
						continue;
					}
					final MultiBarRestEndElement endElement = multiRestElement.getEndElement();
					final double right = endElement.getPosition() + endElement.getPreferredWidth(true, zoom);
					final GroupSpan existing = groupSpans.get(bar);
					if (existing == null) {
						groupSpans.put(bar, new GroupSpan(right));
					} else {
						groupSpans.put(bar, new GroupSpan(Math.max(existing.right(), right)));
					}
				}
			}
		}
		final List<Measure> measures = index.getMeasures();
		final double[] result = new double[measures.size()];
		double prevEdge = barLeft.containsKey(0L) ? barLeft.get(0L) : 0.0;
		int i = 0;
		while (i < measures.size()) {
			final Measure measure = measures.get(i);
			final MultiRestGroup group = measure.multiRestGroup();
			if (group != null && group.firstMeasureIndex() == i) {
				double groupRight = prevEdge;
				final GroupSpan span = groupSpans.get(group.bar());
				if (span != null) {
					groupRight = Math.max(groupRight, span.right());
				}
				if (barRight.containsKey(group.endTick())) {
					groupRight = Math.max(groupRight, barRight.get(group.endTick()));
				}
				final double total = Math.max(0.0, groupRight - prevEdge);
				final int count = Math.max(1, group.measureCount());
				final double[] pieces = HorizontalJustifier.distribute(total, count);
				double gapTotal = 0.0;
				for (int k = 0; k < count && i + k < measures.size(); k++) {
					final double gapExtra = gapWidthForMeasure(boundaries.maxGapWidths(), measures.get(i + k));
					result[i + k] = pieces[k] + gapExtra;
					gapTotal += gapExtra;
				}
				prevEdge += total + gapTotal;
				i += count;
				continue;
			}
			final double endEdge = barRight.containsKey(measure.endTick()) ? barRight.get(measure.endTick())
					: prevEdge;
			final double width = Math.max(0.0, endEdge - prevEdge)
					+ gapWidthForMeasure(boundaries.maxGapWidths(), measure);
			result[i] = width;
			prevEdge += width;
			i++;
		}
		return result;
	}

	private static double gapWidthForMeasure(final Map<Long, Double> maxGapWidths, final Measure measure) {
		double result = 0.0;
		for (final Map.Entry<Long, Double> entry : maxGapWidths.entrySet()) {
			if (entry.getKey() >= measure.startTick() && entry.getKey() < measure.endTick()) {
				result += entry.getValue();
			}
		}
		return result;
	}

	private static Set<Long> beamForbiddenBreakTicks(final List<StaffEditor> staves, final List<Measure> measures) {
		final Set<Long> boundaries = new TreeSet<>();
		for (final Measure measure : measures) {
			boundaries.add(measure.startTick());
		}
		final Set<Long> result = new HashSet<>();
		final Set<MusicalElementsGroup> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		for (final StaffEditor staff : staves) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (!(element instanceof final PositionedMusicalElement positioned)) {
					continue;
				}
				final MusicalElementsGroup group = positioned.getBeamGroup();
				if (group == null || !seen.add(group)) {
					continue;
				}
				long minStart = Long.MAX_VALUE;
				long maxEnd = Long.MIN_VALUE;
				for (int k = 0; k < group.getGroupCount(); k++) {
					final PositionedMusicalElement note = group.getNote(k);
					final long start = note.getStartTime();
					final long end = start + note.getDuration();
					minStart = Math.min(minStart, start);
					maxEnd = Math.max(maxEnd, end);
				}
				if (maxEnd > minStart) {
					for (final Long boundary : boundaries) {
						if (boundary > minStart && boundary < maxEnd) {
							result.add(boundary);
						}
					}
				}
			}
		}
		return result;
	}

	private static double computeLabelIndent(final PrintView view, final PrintSettings settings, final double zoom) {
		final PageSetup pageSetup = settings.getPageSetup();
		if (pageSetup.getStaffLabels() == StaffLabels.NONE) {
			return 0.0;
		}
		final Font font = view.getContext().getScoreFonts().getFont(FontStyle.STAFF_BOLD, 1.0, zoom);
		final FontMetrics metrics = view.getContext().getFontMetrics(font);
		final double cap = zoom * 4.0;
		double maxWidth = 0.0;
		for (final StaffEditor staff : view.getStaves()) {
			final String label = staff.getLabel();
			final String abbr = staff.getLabelAbbr();
			double width = 0.0;
			if (label != null) {
				width = metrics.stringWidth(label);
			}
			if (width >= cap) {
				width = abbr != null ? metrics.stringWidth(abbr) : cap;
			}
			width = Math.min(width, cap);
			maxWidth = Math.max(maxWidth, width);
		}
		return maxWidth <= 0 ? 0.0 : maxWidth + zoom * 0.5;
	}

	private static SystemStartState computeStartState(final PrintView view, final long tick, final boolean first) {
		final List<StaffStartState> states = new ArrayList<>(view.getStaves().size());
		for (final StaffEditor staff : view.getStaves()) {
			Clef clef = new Clef();
			KeySignature key = new KeySignature();
			TimeSignature time = new TimeSignature();
			boolean clefAuthored = false;
			boolean keyAuthored = false;
			boolean timeAuthored = false;
			boolean clefSeen = false;
			boolean keySeen = false;
			boolean timeSeen = false;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				final long start = element.getStartTime();
				if (start > tick) {
					break;
				}
				if (element instanceof final ClefElement clefElement) {
					clef = copyClef(clefElement.getModelElement());
					clefAuthored = start == tick;
					clefSeen = true;
				} else if (element instanceof final KeySignatureElement keyElement) {
					key = new KeySignature(keyElement.getModelElement());
					keyAuthored = start == tick;
					keySeen = true;
				} else if (element instanceof final TimeSignatureElement timeElement) {
					time = copyTimeSignature(timeElement.getModelElement());
					timeAuthored = start == tick;
					timeSeen = true;
				}
			}
			states.add(new StaffStartState(clef, key, time, clefAuthored, keyAuthored, timeAuthored, clefSeen,
					keySeen, timeSeen));
		}
		return new SystemStartState(first, states);
	}

	private static Clef copyClef(final Clef source) {
		final Clef result = new Clef();
		result.setType(source.getType());
		result.setOctaveShift(source.getOctaveShift());
		return result;
	}

	private static TimeSignature copyTimeSignature(final TimeSignature source) {
		final TimeSignature result = new TimeSignature();
		result.setSig(source.getSig());
		result.setBeats(source.getBeats());
		result.setBeatValue(source.getBeatValue());
		return result;
	}

	private static List<CrossSystemArc> collectCrossSystemArcs(final PrintView view, final List<SystemBreak> systems) {
		final List<CrossSystemArc> result = new ArrayList<>();
		if (systems.isEmpty()) {
			return result;
		}
		for (final StaffEditor staff : view.getStaves()) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (!(element instanceof final PositionedMusicalElement positioned)) {
					continue;
				}
				for (final SlurTieArc arc : positioned.getOutgoingSlurTies()) {
					final List<PositionedMusicalElement> chain = arc.getChainElements();
					if (chain.isEmpty()) {
						continue;
					}
					final PositionedMusicalElement source = arc.getSource();
					final PositionedMusicalElement target = chain.get(chain.size() - 1);
					if (source == target) {
						continue;
					}
					final int sourceSystem = systemIndexAtTick(systems, source.getStartTime());
					final int targetSystem = systemIndexAtTick(systems, target.getStartTime());
					if (sourceSystem != targetSystem) {
						result.add(new CrossSystemArc(arc, source, target, sourceSystem, targetSystem,
								staff.getIndex()));
					}
				}
			}
		}
		return result;
	}

	private static int systemIndexAtTick(final List<SystemBreak> systems, final long tick) {
		for (final SystemBreak system : systems) {
			if (tick >= system.startTick() && tick < system.endTick()) {
				return system.index();
			}
		}
		final SystemBreak first = systems.get(0);
		if (tick < first.startTick()) {
			return first.index();
		}
		final SystemBreak last = systems.get(systems.size() - 1);
		if (tick >= last.startTick()) {
			return last.index();
		}
		return last.index();
	}

}
