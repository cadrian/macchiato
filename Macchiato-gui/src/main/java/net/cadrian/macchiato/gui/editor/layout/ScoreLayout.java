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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;

public class ScoreLayout {

	private final ScoreEditor scoreEditor;
	private final List<StaffEditor> staves;

	public ScoreLayout(final ScoreEditor scoreEditor, final List<StaffEditor> staves) {
		this.scoreEditor = scoreEditor;
		this.staves = staves;
	}

	public void stage1(final int startx, final int starty, final double zoom) {
		final int minSpacing = (int) (zoom / 5 + .5);
		final double scaleFactor = zoom / 8.0;

		int x = startx;
		final Map<Long, TimeSlice> timeMap = buildTimeSlices();
		if (timeMap.isEmpty()) {
			return;
		}

		long lastTime = 0;
		for (final TimeSlice slice : timeMap.values()) {
			final long deltaTime = slice.getTime() - lastTime;
			slice.setPosition(x);
			final int spacing = Math.max(minSpacing, (int) (Math.log(1 + deltaTime) * scaleFactor));
			slice.setSpacing(spacing);
			x += spacing;
			lastTime = slice.getTime();
		}
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				final MusicalEvent event = staff.getElement(e);
				final TimeSlice slice = timeMap.get(event.getStartTime());
				event.setPosition(slice.getPosition());
			}
		}

		// At this step, set staves and editor preferred size before going on
		// For now, this also sets their width (will be changed later)

		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			if (ne > 0) {
				final MusicalEvent event = staff.getElement(ne - 1);
				final int pw = event.getPosition() + timeMap.get(event.getStartTime()).getSpacing();
				staff.setPreferredWidth(pw);

				final Dimension ps = staff.getPreferredSize();
				assert ps.width == pw;
				staff.setBounds(startx, starty + preferredHeight, pw, ps.height);

				preferredWidth = Math.max(preferredWidth, pw);
				preferredHeight += ps.height;
			}
		}
		scoreEditor.setPreferredSize(new Dimension(preferredWidth, preferredHeight));
		scoreEditor.setBounds(startx, starty, preferredWidth, preferredHeight);
	}

	private Map<Long, TimeSlice> buildTimeSlices() {
		final Map<Long, TimeSlice> result = new TreeMap<>(); // sorted by time
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				final MusicalEvent event = staff.getElement(e);
				result.computeIfAbsent(event.getStartTime(), t -> new TimeSlice(t)).addEvent(event);
			}
		}
		return result;
	}
}
