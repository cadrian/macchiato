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
package net.cadrian.macchiato.gui.editor.layout;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalEvent;

public class TimeSlice {

	private static final Logger LOGGER = LoggerFactory.getLogger(TimeSlice.class);

	private final long time;
	private final List<MusicalEvent> simultaneousEvents = new ArrayList<>();
	private int position;
	private double width;
	private final double zoom;

	TimeSlice(final long time, final double zoom) {
		this.time = time;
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
		width = Math.max(width, event.getPreferredWidth(zoom));
		simultaneousEvents.add(event);
	}

	public int getPosition() {
		return position;
	}

	public void setPosition(final int position) {
		final int delta = position - this.position;
		for (final MusicalEvent event : simultaneousEvents) {
			event.setPosition(event.getPosition() + delta);
		}
		this.position = position;
	}

	public double getWidth() {
		return width;
	}

	public void computeWidth() {
		double w = 0;
		for (final MusicalEvent event : simultaneousEvents) {
			w = Math.max(w, event.getPosition() + event.getPreferredWidth(zoom) - position);
		}
		width = w;
	}

}
