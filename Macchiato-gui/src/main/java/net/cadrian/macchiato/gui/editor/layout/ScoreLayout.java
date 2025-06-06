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

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.layout.constraint.MusicalEventsConstraintsSolver;
import net.cadrian.macchiato.gui.editor.layout.constraint.TimeSlicesConstraintsSolver;

public class ScoreLayout {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreLayout.class);

	private final ScoreEditor scoreEditor;
	private final List<StaffEditor> staves;
	private final double zoom;
	private final Map<Long, TimeSlice> timeMap;

	public ScoreLayout(final ScoreEditor scoreEditor, final List<StaffEditor> staves, final double zoom) {
		this.scoreEditor = scoreEditor;
		this.staves = staves;
		this.zoom = zoom;
		timeMap = buildTimeMap(staves, zoom);
	}

	/**
	 * Basic layout
	 *
	 * @param startx
	 * @param starty
	 */
	public void stage1(final int startx, final int starty) {
		int x = startx;
		final ArrayList<TimeSlice> timeSlices = new ArrayList<>(timeMap.values());
		final int nt = timeSlices.size();
		for (int t = 0; t < nt; t++) {
			final TimeSlice slice = timeSlices.get(t);
			boolean changed = false;
			int i = 2;
			do {
				final MusicalEventsConstraintsSolver musicalEventsSolver = new MusicalEventsConstraintsSolver(slice,
						zoom);
				boolean musicalEventsChanged = false;
				do {
					musicalEventsChanged = musicalEventsSolver.solve();
				} while (musicalEventsChanged);
				changed = musicalEventsChanged;
				slice.computeWidth();
				slice.setPosition(x);
				final TimeSlicesConstraintsSolver timeSlicesSolver = new TimeSlicesConstraintsSolver(
						timeSlices.subList(t, nt), zoom);
				boolean timeSlicesChanged = false;
				do {
					timeSlicesChanged = timeSlicesSolver.solve();
				} while (timeSlicesChanged);
				changed |= timeSlicesChanged;
				x = (int) (slice.getPosition() + slice.getWidth() + .5);
				if (changed && --i < 0) {
					LOGGER.warn("CONSTRAINTS NOT SOLVED!!!");
					break;
				}
			} while (changed);
		}
	}

	public void setSizes(final int startx, final int starty) {
		// At this step, set staves and editor preferred size before going on
		// For now, this also sets their width (will be changed later)

		int preferredWidth = 0;
		int preferredHeight = 0;
		final int x = 0;
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			if (ne > 0) {
				final MusicalEvent event = staff.getElement(ne - 1);
				final int pw = (int) (event.getPosition() + event.getPreferredWidth(zoom) + .5);
				final int sh = (int) (2 * zoom + .5);
				staff.setX(x);
				staff.setY(preferredHeight);
				staff.setWidth(pw);
				staff.setHeight(sh);

				preferredWidth = Math.max(preferredWidth, pw);
				preferredHeight += sh;
			}
		}
		scoreEditor.setPreferredSize(new Dimension(preferredWidth, preferredHeight));
		scoreEditor.setBounds(startx, starty, preferredWidth, preferredHeight);
	}

	private static Map<Long, TimeSlice> buildTimeMap(final List<StaffEditor> staves, final double zoom) {
		final Map<Long, TimeSlice> result = new TreeMap<>(); // sorted by time
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				final MusicalEvent event = staff.getElement(e);
				result.computeIfAbsent(event.getStartTime(), t -> new TimeSlice(t, zoom)).addEvent(event);
			}
			for (int e = 0; e < ne - 1; e++) {
				final MusicalEvent event1 = staff.getElement(e);
				final MusicalEvent event2 = staff.getElement(e + 1);
				final long t1 = event1.getStartTime();
				final long t2 = event2.getStartTime();
				if (t1 < t2) {
					result.get(t1).addNext(result.get(t2));
				}
			}
		}
		return result;
	}
}
