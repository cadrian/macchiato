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
package net.cadrian.macchiato.gui.editor.layout.constraint;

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
import net.cadrian.macchiato.gui.editor.element.MultiBarRestElement;
import net.cadrian.macchiato.gui.editor.element.NoteElement;
import net.cadrian.macchiato.gui.editor.element.RestElement;
import net.cadrian.macchiato.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiato.gui.editor.layout.TimeSlice;

public class ConstraintsSolver implements MusicalEventVisitor {

	private static final Logger LOGGER = LoggerFactory.getLogger(ConstraintsSolver.class);

	private final TimeSlice slice;
	private final Map<String, List<MusicalEvent>> comparableEvents = new HashMap<>();
	private final Map<MusicalEvent, ConstraintNode> nodes = new HashMap<>();

	public ConstraintsSolver(final TimeSlice slice, final double zoom) {
		LOGGER.debug("Create solver for time slice {}", slice.getTime());
		this.slice = slice;

		// TODO: add a constraint to correctly align note stems

		final Map<StaffEditor, List<MusicalEvent>> eventsPerStaff = new HashMap<>();

		final int nv = slice.getEventsCount();
		for (int v = 0; v < nv; v++) {
			final MusicalEvent event = slice.getEvent(v);
			final ConstraintNode node = new ConstraintNode(event);
			node.setPosition(event.getPosition() - slice.getPosition());
			nodes.put(event, node);
			event.accept(this);
			// assumption: the events are ordered: left elements come before right elements
			eventsPerStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>()).add(event);
		}

		for (final Map.Entry<String, List<MusicalEvent>> entry : comparableEvents.entrySet()) {
			MusicalEvent e = null;
			for (final MusicalEvent event : entry.getValue()) {
				if (e != null && event.getStaff() != e.getStaff()) {
					final ConstraintNode n1 = nodes.get(e);
					final ConstraintNode n2 = nodes.get(event);
					n1.addConstraint(new ConstraintSamePosition(n1, n2));
					n2.addConstraint(new ConstraintSamePosition(n2, n1));
				}
				e = event;
			}
		}

		for (final Map.Entry<StaffEditor, List<MusicalEvent>> entry : eventsPerStaff.entrySet()) {
			final List<MusicalEvent> events = entry.getValue();
			final int nvs = events.size();
			for (int v1 = 0; v1 < nvs - 1; v1++) {
				final MusicalEvent event1 = events.get(v1);
				final ConstraintNode n1 = nodes.get(event1);
				for (int v2 = v1 + 1; v2 < nvs; v2++) {
					final MusicalEvent event2 = events.get(v2);
					final ConstraintNode n2 = nodes.get(event2);
					n2.addConstraint(new ConstraintMinDistance(n1, n2, zoom));
				}
			}
		}
	}

	public boolean solve() {
		boolean result = false;
		for (final ConstraintNode node : nodes.values()) {
			final boolean changed = node.solve();
			result = changed || result;
		}
		if (result) {
			for (final ConstraintNode node : nodes.values()) {
				node.getEvent().setPosition((int) (slice.getPosition() + node.getPosition() + .5));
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
	public void visitMultiBarRestElement(final MultiBarRestElement multiBarRestElement) {
	}

	@Override
	public void visitNoteElement(final NoteElement noteElement) {
		getComparableEventsFor("Note").add(noteElement);
	}

	@Override
	public void visitRestElement(final RestElement restElement) {
		getComparableEventsFor("Rest").add(restElement);
	}

	@Override
	public void visitTimeSignatureElement(final TimeSignatureElement timeSignatureElement) {
		getComparableEventsFor("Timesig").add(timeSignatureElement);
	}

	private List<MusicalEvent> getComparableEventsFor(final String key) {
		return comparableEvents.computeIfAbsent(key, k -> new ArrayList<>());
	}

}
