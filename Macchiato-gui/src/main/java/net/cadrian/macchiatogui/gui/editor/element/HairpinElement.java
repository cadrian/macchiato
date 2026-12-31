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
import java.awt.geom.Path2D;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.nwc.model.HairPin;

public class HairpinElement {

	private final HairPin type;
	private final PositionedMusicalElement first;
	private final PositionedMusicalElement last;
	private final float pos;
	private final MusicFont musicFont;

	public HairpinElement(final MusicFont musicFont, final HairPin type, final PositionedMusicalElement first,
			final PositionedMusicalElement last, final float pos) {
		this.musicFont = musicFont;
		this.type = type;
		this.first = first;
		this.last = last;
		this.pos = pos;
	}

	public HairPin getType() {
		return type;
	}

	public PositionedMusicalElement getFirst() {
		return first;
	}

	public PositionedMusicalElement getLast() {
		return last;
	}

	public double[] getVerticalDrawExtent(final double zoom) {
		final double center = -EditorUtils.getPosition(pos, musicFont, zoom);
		final double half = 0.5 * EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		return new double[] { center - half, center + half };
	}

	public double getSpanX0(final double zoom) {
		return first.getPosition();
	}

	public double getSpanX1(final double zoom) {
		return last.getPosition() + last.getPreferredWidth(false, zoom);
	}

	public void draw(final Graphics2D g2, final double staffX, final double elementOriginY, final double zoom) {
		final double x0 = staffX + getSpanX0(zoom);
		final double x1 = staffX + getSpanX1(zoom);
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double y = elementOriginY - EditorUtils.getPosition(pos, musicFont, zoom);
		final double half = 0.5 * pps;
		final Path2D wedge = new Path2D.Double();
		if (type == HairPin.CRESCENDO) {
			wedge.moveTo(x0, y);
			wedge.lineTo(x1, y - half);
			wedge.moveTo(x0, y);
			wedge.lineTo(x1, y + half);
		} else {
			wedge.moveTo(x0, y - half);
			wedge.lineTo(x1, y);
			wedge.moveTo(x0, y + half);
			wedge.lineTo(x1, y);
		}
		g2.draw(wedge);
	}

}
