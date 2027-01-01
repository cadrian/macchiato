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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.FlowElement;
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.gui.editor.element.MarkerElement;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiatogui.gui.editor.element.MpcElement;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.SustainPedalElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoElement;
import net.cadrian.macchiatogui.gui.editor.element.TempoVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;

public class MusicalEventsConstraintsSolver implements MusicalEventVisitor, ConstraintsSolver<MusicalEvent> {

	private static final Logger LOGGER = LoggerFactory.getLogger(MusicalEventsConstraintsSolver.class);

	// Structural alignment wins when two cross-staff groups have conflicting order.
	private static final List<String> ALIGNMENT_PRIORITY = List.of("Bar", "BarEnd", "Timesig", "Keysig", "Clef",
			"MultiBarRestStart", "MultiBarRestEnd", "Ending", "PositionedMusical", "Tempo", "TempoVariance",
			"Dynamic", "DynamicVariance", "Text", "InstrumentChange", "Mpc", "SustainPedal");

	private final TimeSlice slice;
	private final Map<String, List<MusicalEvent>> comparableEvents = new HashMap<>();
	private final Map<MusicalEvent, ConstraintNode<MusicalEvent>> nodes = new HashMap<>();
	private final List<double[]> groupMaxima = new ArrayList<>();

	public MusicalEventsConstraintsSolver(final TimeSlice slice, final boolean viewerMode, final double zoom) {
		this.slice = slice;

		final Map<StaffEditor, List<MusicalEvent>> eventsPerStaff = new HashMap<>();

		final int nv = slice.getEventsCount();
		for (int v = 0; v < nv; v++) {
			final MusicalEvent event = slice.getEvent(v);
			final ConstraintNode<MusicalEvent> node = new ConstraintNode<>(event);
			node.setPosition(event.getPosition() - slice.getPosition());
			nodes.put(event, node);
			event.accept(this);
			// assumption: the events are ordered: left elements come before right elements
			if (event.isLayoutEvent()) {
				eventsPerStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>()).add(event);
			}
		}

		final Map<MusicalEvent, String> eventTypes = new HashMap<>();
		final Map<String, Map<StaffEditor, MusicalEvent>> representativesByType = new LinkedHashMap<>();
		for (final Map.Entry<String, List<MusicalEvent>> entry : comparableEvents.entrySet()) {
			final String type = entry.getKey();
			final List<MusicalEvent> events = entry.getValue();
			for (final MusicalEvent event : events) {
				eventTypes.put(event, type);
			}
			if (events.size() < 2) {
				continue;
			}
			// Only the last same-type event per staff represents that staff for
			// cross-staff alignment (e.g. a regular bar immediately followed by
			// the staff's ending bar: only the ending bar competes for alignment
			// with other staves; the regular bar is governed purely by
			// MinDistance against it, below — never pulled toward other staves).
			// This also fixes a latent contradiction the previous pairwise
			// exclusion (skip same-staff pairs) didn't fully cover: with 3+
			// staves, a staff's *earlier* same-type duplicate could still get
			// pulled toward a different staff's single event, fighting the
			// MinDistance against its own staff's later duplicate.
			final Map<StaffEditor, MusicalEvent> representativePerStaff = new LinkedHashMap<>();
			for (final MusicalEvent event : events) {
				representativePerStaff.put(event.getStaff(), event);
			}
			if (representativePerStaff.size() >= 2) {
				representativesByType.put(type, representativePerStaff);
			}
		}

		// A staff can order two aligned types differently from another staff
		// (for example Dynamic before Bar on one staff and Bar before Dynamic on
		// another after a single-staff edit shifts its slices). Adding both
		// cross-staff group alignments together with per-staff MinDistance
		// creates a positive cycle, so select an acyclic, priority-ordered
		// subset of groups.
		final Map<String, Set<String>> orderEdges = buildTypeOrderEdges(eventsPerStaff, eventTypes, representativesByType);
		final List<String> candidates = new ArrayList<>(representativesByType.keySet());
		candidates.sort(Comparator.comparingInt(MusicalEventsConstraintsSolver::alignmentRank)
				.thenComparing(Comparator.naturalOrder()));
		final Set<String> acceptedTypes = new LinkedHashSet<>();
		for (final String candidate : candidates) {
			final Set<String> trial = new LinkedHashSet<>(acceptedTypes);
			trial.add(candidate);
			if (hasOrderingCycle(trial, orderEdges)) {
				LOGGER.debug("Skipping conflicting cross-staff alignment for {} at time {}", candidate, slice.getTime());
			} else {
				acceptedTypes.add(candidate);
			}
		}

		for (final String type : acceptedTypes) {
			// Broadcast to a single shared group maximum instead of pairwise
			// comparisons — converges in a small, constant number of passes
			// regardless of how many members are in the group (see
			// MusicalEventsConstraintGroupPosition), instead of needing more
			// passes the more staves are involved.
			final double[] groupMax = { Double.NEGATIVE_INFINITY };
			groupMaxima.add(groupMax);
			for (final MusicalEvent event : representativesByType.get(type).values()) {
				final ConstraintNode<MusicalEvent> node = nodes.get(event);
				node.addConstraint(new MusicalEventsConstraintGroupPosition(node, viewerMode, groupMax));
			}
		}

		for (final Map.Entry<StaffEditor, List<MusicalEvent>> entry : eventsPerStaff.entrySet()) {
			final List<MusicalEvent> events = entry.getValue();
			final int nvs = events.size();
			for (int v1 = 0; v1 < nvs - 1; v1++) {
				final MusicalEvent event1 = events.get(v1);
				final ConstraintNode<MusicalEvent> n1 = nodes.get(event1);
				for (int v2 = v1 + 1; v2 < nvs; v2++) {
					final MusicalEvent event2 = events.get(v2);
					final ConstraintNode<MusicalEvent> n2 = nodes.get(event2);
					final Constraint<MusicalEvent> constraint;
					if (event1 instanceof BarElement && event2 instanceof BarElement) {
						// Two consecutive bar-lines (e.g. a regular bar immediately
						// followed by the staff's ending bar) need a more generous
						// gap than the generic rule gives two thin bar glyphs.
						constraint = new MusicalEventsConstraintBarMinDistance(n1, n2, viewerMode, zoom);
					} else {
						constraint = new MusicalEventsConstraintMinDistance(n1, n2, viewerMode, zoom);
					}
					n1.addConstraint(constraint);
				}
			}
		}
	}

	private static int alignmentRank(final String type) {
		final int index = ALIGNMENT_PRIORITY.indexOf(type);
		return index < 0 ? ALIGNMENT_PRIORITY.size() : index;
	}

	private static Map<String, Set<String>> buildTypeOrderEdges(final Map<StaffEditor, List<MusicalEvent>> eventsPerStaff,
			final Map<MusicalEvent, String> eventTypes,
			final Map<String, Map<StaffEditor, MusicalEvent>> representativesByType) {
		final Map<String, Set<String>> edges = new HashMap<>();
		for (final Map.Entry<StaffEditor, List<MusicalEvent>> entry : eventsPerStaff.entrySet()) {
			final StaffEditor staff = entry.getKey();
			final List<String> sequence = new ArrayList<>();
			for (final MusicalEvent event : entry.getValue()) {
				final String type = eventTypes.get(event);
				if (type == null) {
					continue;
				}
				final Map<StaffEditor, MusicalEvent> reps = representativesByType.get(type);
				if (reps != null && reps.get(staff) == event) {
					sequence.add(type);
				}
			}
			for (int i = 0; i < sequence.size(); i++) {
				for (int j = i + 1; j < sequence.size(); j++) {
					edges.computeIfAbsent(sequence.get(i), k -> new LinkedHashSet<>()).add(sequence.get(j));
				}
			}
		}
		return edges;
	}

	private static boolean hasOrderingCycle(final Set<String> types, final Map<String, Set<String>> orderEdges) {
		final Map<String, Integer> indegree = new HashMap<>();
		for (final String type : types) {
			indegree.put(type, 0);
		}
		for (final String from : types) {
			final Set<String> targets = orderEdges.get(from);
			if (targets == null) {
				continue;
			}
			for (final String to : targets) {
				if (types.contains(to)) {
					indegree.put(to, indegree.get(to) + 1);
				}
			}
		}
		final Deque<String> queue = new ArrayDeque<>();
		for (final Map.Entry<String, Integer> entry : indegree.entrySet()) {
			if (entry.getValue() == 0) {
				queue.add(entry.getKey());
			}
		}
		int visited = 0;
		while (!queue.isEmpty()) {
			final String type = queue.remove();
			visited++;
			final Set<String> targets = orderEdges.get(type);
			if (targets == null) {
				continue;
			}
			for (final String to : targets) {
				if (types.contains(to)) {
					final int next = indegree.get(to) - 1;
					indegree.put(to, next);
					if (next == 0) {
						queue.add(to);
					}
				}
			}
		}
		return visited != types.size();
	}

	/**
	 * Reset node positions from the current event/slice positions and clear
	 * shared group maxima before another relaxation pass.
	 */
	public void reset() {
		for (final ConstraintNode<MusicalEvent> node : nodes.values()) {
			node.setPosition(node.getObject().getPosition() - slice.getPosition());
		}
		for (final double[] groupMax : groupMaxima) {
			groupMax[0] = Double.NEGATIVE_INFINITY;
		}
	}

	@Override
	public boolean solve() {
		boolean result = false;
		for (final ConstraintNode<MusicalEvent> node : nodes.values()) {
			final boolean changed = node.solve();
			result |= changed;
		}
		if (result) {
			for (final ConstraintNode<MusicalEvent> node : nodes.values()) {
				node.getObject().setPosition(slice.getPosition() + node.getPosition());
			}
		}
		return result;
	}

	@Override
	public void visitBoundaryElement(final BoundaryElement boundaryElement) {
		// layout markers only: no constraints, no comparable events
	}

	@Override
	public void visitMarkerElement(final MarkerElement markerElement) {
		// layout markers only: no constraints, no comparable events
	}

	@Override
	public void visitFlowElement(final FlowElement flowElement) {
		getComparableEventsFor("Flow").add(flowElement);
	}

	@Override
	public void visitRestChordElement(final RestChordElement restChordElement) {
		getComparableEventsFor("PositionedMusical").add(restChordElement);
	}

	@Override
	public void visitBarElement(final BarElement barElement) {
		if (barElement.isSyntheticStart()) {
			return;
		}
		final StaffEditor staff = barElement.getStaff();
		final boolean closing = staff != null && staff.getModelStaff() != null
				&& staff.getModelStaff().getClosingBar() == barElement.getModelElement();
		getComparableEventsFor(closing ? "BarEnd" : "Bar").add(barElement);
	}

	@Override
	public void visitClefElement(final ClefElement clefElement) {
		getComparableEventsFor("Clef").add(clefElement);
	}

	@Override
	public void visitKeySignatureElement(final KeySignatureElement keySignatureElement) {
		getComparableEventsFor("Keysig").add(keySignatureElement);
	}

	@Override
	public void visitMultiBarRestStartElement(final MultiBarRestStartElement multiBarRestElement) {
		getComparableEventsFor("MultiBarRestStart").add(multiBarRestElement);
	}

	@Override
	public void visitMultiBarRestEndElement(final MultiBarRestEndElement multiBarRestEndElement) {
		getComparableEventsFor("MultiBarRestEnd").add(multiBarRestEndElement);
	}

	@Override
	public void visitPositionedMusicalElement(final PositionedMusicalElement positionedMusicalElement) {
		getComparableEventsFor("PositionedMusical").add(positionedMusicalElement);
	}

	@Override
	public void visitTimeSignatureElement(final TimeSignatureElement timeSignatureElement) {
		getComparableEventsFor("Timesig").add(timeSignatureElement);
	}

	@Override
	public void visitTempoElement(final TempoElement tempoElement) {
		getComparableEventsFor("Tempo").add(tempoElement);
	}

	@Override
	public void visitDynamicElement(final DynamicElement dynamicElement) {
		getComparableEventsFor("Dynamic").add(dynamicElement);
	}

	@Override
	public void visitDynamicVarianceElement(final DynamicVarianceElement dynamicVarianceElement) {
		getComparableEventsFor("DynamicVariance").add(dynamicVarianceElement);
	}

	@Override
	public void visitTempoVarianceElement(final TempoVarianceElement tempoVarianceElement) {
		getComparableEventsFor("TempoVariance").add(tempoVarianceElement);
	}

	@Override
	public void visitSustainPedalElement(final SustainPedalElement sustainPedalElement) {
		getComparableEventsFor("SustainPedal").add(sustainPedalElement);
	}

	@Override
	public void visitEndingElement(final EndingElement endingElement) {
		getComparableEventsFor("Ending").add(endingElement);
	}

	@Override
	public void visitInstrumentChangeElement(final InstrumentChangeElement instrumentChangeElement) {
		getComparableEventsFor("InstrumentChange").add(instrumentChangeElement);
	}

	@Override
	public void visitMpcElement(final MpcElement mpcElement) {
		getComparableEventsFor("Mpc").add(mpcElement);
	}

	@Override
	public void visitTextElement(final TextElement textElement) {
		getComparableEventsFor("Text").add(textElement);
	}

	@Override
	public void visitUserObjectElement(final UserObjectElement userObjectElement) {
		getComparableEventsFor("UserObject").add(userObjectElement);
	}

	private List<MusicalEvent> getComparableEventsFor(final String key) {
		return comparableEvents.computeIfAbsent(key, k -> new ArrayList<>());
	}

}
