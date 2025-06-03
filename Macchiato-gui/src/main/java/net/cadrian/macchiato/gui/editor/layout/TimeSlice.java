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

public class TimeSlice {

	private final long time;
	private final List<MusicalEvent> simultaneousEvents = new ArrayList<>();
	private int position;
	private int spacing;

	TimeSlice(final long time) {
		this.time = time;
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
		simultaneousEvents.add(event);
	}

	public int getPosition() {
		return position;
	}

	public void setPosition(final int position) {
		this.position = position;
	}

	public int getSpacing() {
		return spacing;
	}

	public void setSpacing(final int spacing) {
		this.spacing = spacing;
	}

}
