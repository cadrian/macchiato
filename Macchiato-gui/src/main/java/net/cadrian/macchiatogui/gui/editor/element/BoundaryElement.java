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

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;

public class BoundaryElement extends AbstractTimelessMusicalElement {

	/** NWC Spacer/Gap width units to pixels, calibrated in print layout phase. */
	private static final double GAP_WIDTH_FACTOR = 1.0 / 100.0;

	private final Boundary modelElement;
	private final MusicFont musicFont;

	public BoundaryElement(final long startTime, final MusicFont musicFont, final Boundary boundary) {
		super(startTime, ElementStyle.of(boundary));
		modelElement = boundary;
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
		final double top = staff != null ? staff.getStaffTopY() : y - 2 * zoom / 4;
		final double bottom = staff != null ? staff.getStaffBottomY() : y + 2 * zoom / 4;
		final double center = (top + bottom) / 2.0;
		final BoundaryStyle style = modelElement.getStyle();
		final Color markerColor = invisibleColor();
		final double width = getPreferredWidth(false, zoom);
		final double markerX = x + width / 2.0;

		switch (style) {
		case COLLAPSE:
			g2.setColor(markerColor);
			drawArrow(g2, markerX, top, center - zoom * 0.1, zoom);
			drawArrow(g2, markerX, bottom, center + zoom * 0.1, zoom);
			break;
		case END_COLLAPSE:
			g2.setColor(markerColor);
			drawArrow(g2, markerX, center - zoom * 0.1, top, zoom);
			drawArrow(g2, markerX, center + zoom * 0.1, bottom, zoom);
			break;
		case NEW_SIZE:
		case RESET:
			drawBoundarySize(g2, markerX, top, bottom, center, zoom, staff, style, markerColor);
			break;
		case GAP:
			drawGap(g2, x, top, bottom, zoom, staff);
			break;
		case NEW_SYSTEM:
			g2.setColor(markerColor);
			final Font font = new Font(Font.DIALOG, Font.PLAIN, (int) Math.max(8, zoom / 2.0));
			g2.setFont(font);
			g2.drawString("\u00b6", (float) markerX, (float) (center + zoom * 0.18));
			break;
		default:
			throw new IllegalStateException("unexpected boundary style");
		}
	}

	private void drawBoundarySize(final Graphics2D g2, final double x, final double top, final double bottom,
			final double center, final double zoom, final StaffEditor staff, final BoundaryStyle style,
			final Color markerColor) {
		final int defaultTop;
		final int defaultBottom;
		if (style == BoundaryStyle.NEW_SIZE) {
			defaultTop = staff != null ? staff.getBoundaryTop() : 0;
			defaultBottom = staff != null ? staff.getBoundaryBottom() : 0;
		} else {
			defaultTop = 0;
			defaultBottom = 0;
		}
		final double extraTop = EditorUtils.getPosition(Math.max(0, modelElement.getUpper() - defaultTop), musicFont,
				zoom);
		final double extraBottom = EditorUtils.getPosition(Math.max(0, modelElement.getLower() - defaultBottom),
				musicFont, zoom);
		g2.setColor(markerColor);
		drawArrow(g2, x, center, top - extraTop, zoom);
		drawArrow(g2, x, center, bottom + extraBottom, zoom);
	}

	private void drawGap(final Graphics2D g2, final double x, final double top, final double bottom,
			final double zoom, final StaffEditor staff) {
		final double gapWidth = getGapWidthPixels(zoom);
		final Color previous = g2.getColor();
		final Color background = staff != null && staff.isFocused() ? ThemeColor.EDITOR_ACTIVE_BACKGROUND.getColor()
				: ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor();
		g2.setColor(background);
		g2.fillRect((int) Math.round(x), (int) Math.round(top - zoom * 0.35), (int) Math.round(gapWidth),
				(int) Math.round(bottom - top + zoom * 0.7));
		g2.setColor(invisibleColor());
		final double center = (top + bottom) / 2.0;
		g2.drawLine((int) Math.round(x), (int) Math.round(center), (int) Math.round(x + gapWidth),
				(int) Math.round(center));
		final int tick = Math.max(2, (int) Math.round(zoom / 8.0));
		for (double tickX = x; tickX <= x + gapWidth; tickX += Math.max(4.0, zoom / 4.0)) {
			g2.drawLine((int) Math.round(tickX), (int) Math.round(center - tick), (int) Math.round(tickX),
					(int) Math.round(center + tick));
		}
		g2.setColor(previous);
	}

	private static void drawArrow(final Graphics2D g2, final double x, final double fromY, final double toY,
			final double zoom) {
		final int xi = (int) Math.round(x);
		final int y0 = (int) Math.round(fromY);
		final int y1 = (int) Math.round(toY);
		g2.drawLine(xi, y0, xi, y1);
		final int dir = y1 >= y0 ? 1 : -1;
		final int size = Math.max(3, (int) Math.round(zoom / 6.0));
		g2.drawLine(xi, y1, xi - size, y1 - dir * size);
		g2.drawLine(xi, y1, xi + size, y1 - dir * size);
	}

	public double getGapWidthPixels(final double zoom) {
		return getGapWidthPixels(modelElement.getWidth(), zoom);
	}

	public static double getGapWidthPixels(final int width, final double zoom) {
		return Math.max(zoom, width * zoom * GAP_WIDTH_FACTOR);
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		if (viewerMode || !isVisible(viewerMode)) {
			return 0;
		}
		if (modelElement.getStyle() == BoundaryStyle.GAP) {
			return getGapWidthPixels(zoom);
		}
		return Math.max(zoom * 0.35, 2.0);
	}

	@Override
	public boolean isLayoutEvent() {
		final StaffEditor staff = getStaff();
		return staff == null || !staff.getViewContext().isPrintMode();
	}

	@Override
	public double getDrawMaxX(final boolean viewerMode, final double zoom) {
		return getPosition() + getPreferredWidth(viewerMode, zoom);
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitBoundaryElement(this);
	}

	@Override
	public Boundary getModelElement() {
		return modelElement;
	}

	@Override
	public String toString() {
		return "BoundaryElement [style=" + modelElement.getStyle() + ", " + super.toString() + "]";
	}

}
