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
package net.cadrian.macchiato.gui.editor.constraint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarElement;
import net.cadrian.macchiato.gui.editor.element.ClefElement;
import net.cadrian.macchiato.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestEndElement;
import net.cadrian.macchiato.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiato.gui.editor.layout.TimeSlice;

public class MusicalEventsConstraintsSolver implements MusicalEventVisitor, ConstraintsSolver<MusicalEvent> {

	private static final Logger LOGGER = LoggerFactory.getLogger(MusicalEventsConstraintsSolver.class);

	private final TimeSlice slice;
	private final Map<String, List<MusicalEvent>> comparableEvents = new HashMap<>();
	private final Map<MusicalEvent, ConstraintNode<MusicalEvent>> nodes = new HashMap<>();

	public MusicalEventsConstraintsSolver(final TimeSlice slice, final double zoom) {
		// LOGGER.debug("Create solver for time slice {}", slice.getTime());
		this.slice = slice;

		// TODO: add a constraint to correctly align note stems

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

		int n = 0;

		for (final Map.Entry<String, List<MusicalEvent>> entry : comparableEvents.entrySet()) {
			final List<MusicalEvent> events = entry.getValue();
			final int nvs = events.size();
			for (int v1 = 0; v1 < nvs - 1; v1++) {
				final MusicalEvent event1 = events.get(v1);
				final ConstraintNode<MusicalEvent> n1 = nodes.get(event1);
				for (int v2 = v1 + 1; v2 < nvs; v2++) {
					final MusicalEvent event2 = events.get(v2);
					if (event1.getStaff() == event2.getStaff()) {
						// Same-staff same-type events at the same time slice (e.g. a
						// regular bar immediately followed by the staff's ending bar)
						// are sequential, not meant to align — they only need
						// MinDistance (below), never SamePosition. Applying both would
						// be a direct contradiction: one pulls them together, the
						// other pushes them apart, and neither ever settles.
						continue;
					}
					final ConstraintNode<MusicalEvent> n2 = nodes.get(event2);
					final MusicalEventsConstraintSamePosition constraint = new MusicalEventsConstraintSamePosition(n1,
							n2);
					n1.addConstraint(constraint);
					n++;
				}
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
						constraint = new MusicalEventsConstraintBarMinDistance(n1, n2, zoom);
					} else {
						constraint = new MusicalEventsConstraintMinDistance(n1, n2, zoom);
					}
					n1.addConstraint(constraint);
					n++;
				}
			}
		}

		LOGGER.debug("Created {} constraints", n);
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

	private List<MusicalEvent> getComparableEventsFor(final String key) {
		return comparableEvents.computeIfAbsent(key, k -> new ArrayList<>());
	}

}
