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
import java.util.Set;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class TimeSlice {

	private static final Logger LOGGER = LoggerFactory.getLogger(TimeSlice.class);

	private final long time;
	private final List<MusicalEvent> simultaneousEvents = new ArrayList<>();
	private double position = -1;
	private final boolean viewerMode;
	private final double zoom;
	private final Set<TimeSlice> next = new TreeSet<>((s1, s2) -> Long.compare(s1.getTime(), s2.getTime()));

	TimeSlice(final long time, final boolean viewerMode, final double zoom) {
		this.time = time;
		this.viewerMode = viewerMode;
		this.zoom = zoom;
	}

	public long getTime() {
		return time;
	}

	public int getEventsCount() {
		return simultaneousEvents.size();
	}

	public MusicalEvent getEvent(final int index) {
		return simultaneousEvents.get(index);
	}

	public void addEvent(final MusicalEvent event) {
		event.setPosition(position);
		simultaneousEvents.add(event);
	}

	/**
	 * Insert events before the existing events of this slice, preserving their
	 * relative order. Used by print layout to add synthetic system-start
	 * clef/key/time/bars before the first measure events.
	 */
	public void addEventsFirst(final List<MusicalEvent> events) {
		for (int i = events.size() - 1; i >= 0; i--) {
			final MusicalEvent event = events.get(i);
			event.setPosition(position);
			simultaneousEvents.add(0, event);
		}
		cachedMaxWidth = -1;
		cachedMinWidth = -1;
	}

	public double getPosition() {
		return position;
	}

	public void addNext(final TimeSlice slice) {
		if (slice.getTime() <= getTime()) {
			throw new IllegalStateException("invalid next slice");
		}
		next.add(slice);
	}

	public Set<TimeSlice> getNext() {
		return next;
	}

	public void setPosition(final double position) {
		final double delta = position - this.position;
		if (delta != 0) {
			for (final MusicalEvent event : simultaneousEvents) {
				event.setPosition(event.getPosition() + delta);
			}
			this.position = position;
			cachedMaxWidth = -1;
			cachedMinWidth = -1;
		}
	}

	private double cachedMaxWidth = -1;

	public double computeMaxWidth() {
		if (cachedMaxWidth < 0) {
			double result = 0;
			for (final MusicalEvent event : simultaneousEvents) {
				if (event.isLayoutEvent()) {
					result = Math.max(result, getPreferredEventWidth(event));
				}
			}
			cachedMaxWidth = result;
		}
		return cachedMaxWidth;
	}

	private double cachedMinWidth = -1;

	public double computeMinWidth() {
		if (cachedMinWidth < 0) {
			double result = Double.POSITIVE_INFINITY;
			for (final MusicalEvent event : simultaneousEvents) {
				if (event.isLayoutEvent()) {
					result = Math.min(result, getPreferredEventWidth(event));
				}
			}
			if (result == Double.POSITIVE_INFINITY) {
				result = 0;
			} else if (result == 0) {
				LOGGER.warn("*** {}: min width = 0!!", time / NoteDuration.Tick.WHOLE);
			}
			cachedMinWidth = result;
		}
		return cachedMinWidth;
	}

	private double getPreferredEventWidth(final MusicalEvent event) {
		return event.getPosition() + event.getPreferredWidth(viewerMode, zoom) - position;
	}

	@Override
	public String toString() {
		return "TimeSlice [time=" + time + ", position=" + position + ", viewerMode=" + viewerMode + ", zoom=" + zoom
				+ "]";
	}

}
