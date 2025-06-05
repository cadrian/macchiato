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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.gui.editor.MusicalEvent;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.layout.constraint.ConstraintsSolver;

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
		LOGGER.debug("**** STAGE 1");

		final int minSpacing = (int) (zoom / 5 + .5);
		final double scaleFactor = zoom / 12.0;

		int x = startx;
		TimeSlice lastSlice = null;
		NoteSpacer lastSpacer = null;
		for (final TimeSlice slice : timeMap.values()) {
			final long time = slice.getTime();
			LOGGER.debug("** Time: {}", time);
			LOGGER.debug("   x={}", x);
			final long deltaTime = lastSlice == null ? time : time - lastSlice.getTime();
			final ConstraintsSolver solver = new ConstraintsSolver(slice, zoom);
			boolean changed = false;
			do {
				do {
					changed = solver.solve();
				} while (changed);
				slice.computeWidth();
				LOGGER.debug("   width={}", slice.getWidth());
				final NoteSpacer spacer = new NoteSpacer(slice);
				if (lastSlice == null) {
					slice.setPosition((int) (x + .5));
					x += (int) (slice.getWidth() + .5);
				} else {
					final double spacing = Math.max(slice.getWidth() - spacer.getNoteRelativePosition() + minSpacing,
							Math.log(1 + deltaTime) * scaleFactor);
					final double dPos = lastSpacer.getNoteRelativePosition() + spacing
							- spacer.getNoteRelativePosition();
					slice.setPosition((int) (x + dPos + .5));
					changed = slice.getPosition() > lastSlice.getPosition() + lastSlice.getWidth();
					LOGGER.debug("   spacing={}, changed={}", spacing, changed);
					if (!changed) {
						x += (int) (dPos + slice.getWidth() - spacer.getNoteRelativePosition() + .5);
					}
				}
				lastSlice = slice;
				lastSpacer = spacer;
			} while (changed);
		}
	}

	public void setSizes(final int startx, final int starty) {
		// At this step, set staves and editor preferred size before going on
		// For now, this also sets their width (will be changed later)

		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			if (ne > 0) {
				final MusicalEvent event = staff.getElement(ne - 1);
				final int pw = (int) (event.getPosition() + event.getPreferredWidth(zoom) + .5);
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

	private static Map<Long, TimeSlice> buildTimeMap(final List<StaffEditor> staves, final double zoom) {
		final Map<Long, TimeSlice> result = new TreeMap<>(); // sorted by time
		for (final StaffEditor staff : staves) {
			final int ne = staff.getElementsCount();
			for (int e = 0; e < ne; e++) {
				final MusicalEvent event = staff.getElement(e);
				result.computeIfAbsent(event.getStartTime(), t -> new TimeSlice(t, zoom)).addEvent(event);
			}
		}
		return result;
	}
}
