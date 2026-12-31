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
package net.cadrian.macchiatogui.gui.editor.element;

import java.awt.Graphics2D;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.nwc.model.Marker;

public class MarkerElement extends AbstractTimelessMusicalElement {

	private final Marker modelElement;
	private final MusicFont musicFont;

	public MarkerElement(final long startTime, final MusicFont musicFont, final Marker marker) {
		super(startTime, ElementStyle.of(marker));
		modelElement = marker;
		this.musicFont = musicFont;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (viewerMode || !isVisible(viewerMode)) {
			return;
		}
		final StaffEditor staff = getStaff();
		if (staff != null && staff.getViewContext().isPrintMode()) {
			return;
		}
		final double width = getPreferredWidth(false, zoom);
		final double centerX = x + width / 2.0;
		final double centerY = staff != null ? staff.getStaffPositionY(modelElement.getPosition())
				: y - EditorUtils.getPosition(modelElement.getPosition(), musicFont, zoom);
		final int size = Math.max(2, (int) Math.round(zoom / 12.0));
		final int cx = (int) Math.round(centerX);
		final int cy = (int) Math.round(centerY);
		g2.setColor(invisibleColor());
		g2.fillOval(cx - size, cy - size, size * 2, size * 2);
		g2.fillPolygon(new int[] { cx + size / 2, cx + size * 2, cx + size / 2 },
				new int[] { cy - size, cy, cy + size }, 3);
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (viewerMode || !isVisible(viewerMode)) {
			return 0;
		}
		return Math.max(zoom * 0.25, 2.0);
	}

	@Override
	public boolean isLayoutEvent() {
		final StaffEditor staff = getStaff();
		return staff == null || !staff.getViewContext().isPrintMode();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitMarkerElement(this);
	}

	@Override
	public Marker getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "MarkerElement [targets=" + modelElement.getTargets() + ", pos=" + modelElement.getPosition() + "]";
	}

}
