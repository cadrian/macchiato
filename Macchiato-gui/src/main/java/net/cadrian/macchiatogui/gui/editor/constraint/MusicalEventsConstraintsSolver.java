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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicElement;
import net.cadrian.macchiatogui.gui.editor.element.DynamicVarianceElement;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.gui.editor.element.InstrumentChangeElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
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
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;

public class MusicalEventsConstraintsSolver implements MusicalEventVisitor, ConstraintsSolver<MusicalEvent> {

	private final TimeSlice slice;
	private final Map<String, List<MusicalEvent>> comparableEvents = new HashMap<>();
	private final Map<MusicalEvent, ConstraintNode<MusicalEvent>> nodes = new HashMap<>();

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
			eventsPerStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>()).add(event);
		}

		for (final Map.Entry<String, List<MusicalEvent>> entry : comparableEvents.entrySet()) {
			final List<MusicalEvent> events = entry.getValue();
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
			if (representativePerStaff.size() < 2) {
				// Everything here is on the same staff; nothing to align across
				// staves.
				continue;
			}
			// Broadcast to a single shared group maximum instead of pairwise
			// comparisons — converges in a small, constant number of passes
			// regardless of how many staves are in the group (see
			// MusicalEventsConstraintGroupPosition), instead of needing more
			// passes the more staves are involved.
			final double[] groupMax = { Double.NEGATIVE_INFINITY };
			for (final MusicalEvent event : representativePerStaff.values()) {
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
	public void visitBarElement(final BarElement barElement) {
		getComparableEventsFor("Bar").add(barElement);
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

	private List<MusicalEvent> getComparableEventsFor(final String key) {
		return comparableEvents.computeIfAbsent(key, k -> new ArrayList<>());
	}

}
