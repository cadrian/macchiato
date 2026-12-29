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
package net.cadrian.macchiatogui.gui.editor;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import javax.swing.JViewport;

/**
 * Captures and restores the scroll viewport around relayout: focused staff
 * position, pinned bar X, mouse-anchored zoom point, and cursor/focused-staff
 * visibility.
 */
final class ViewportAnchorController {

	/**
	 * Anchor for viewport restoration after relayout. Captures focused staff index,
	 * Y offset within that staff, and bar-pinning data.
	 */
	record ViewportAnchor(int focusedStaffIndex, int yInStaff, int viewX, int barIndex, double oldBarX) {
	}

	private final ScoreEditor editor;

	private double pendingZoomContentX = Double.NaN;
	private double pendingZoomContentY = Double.NaN;
	private int pendingZoomMouseViewX;
	private int pendingZoomMouseViewY;

	ViewportAnchorController(final ScoreEditor editor) {
		this.editor = editor;
	}

	ViewportAnchor snapshot() {
		final Rectangle visible = editor.getVisibleRect();
		if (visible == null || visible.width <= 0 || visible.height <= 0 || editor.getParent() == null) {
			return null;
		}
		final int focusedStaffIndex = editor.getFocusedStaffIndex();
		int yInStaff = 0;
		if (focusedStaffIndex >= 0 && focusedStaffIndex < editor.getStaves().size()) {
			final StaffEditor staff = editor.getStaves().get(focusedStaffIndex);
			yInStaff = Math.max(0, visible.y - (int) staff.getY());
		}
		final List<Double> bars = editor.getBarsHeaderComponent().barPositions;
		final int barIndex = PlayHighlight.pickBarIndex(bars, visible.x, visible.width);
		double oldBarX = 0.0;
		if (barIndex >= 0 && barIndex < (bars != null ? bars.size() : 0)) {
			oldBarX = bars.get(barIndex);
		}
		return new ViewportAnchor(focusedStaffIndex, yInStaff, visible.x, barIndex, oldBarX);
	}

	void prepareZoom(final double oldZoom, final double newZoom, final int mouseX, final int mouseY) {
		if (oldZoom > 0 && newZoom > 0) {
			final Rectangle visible = editor.getVisibleRect();
			pendingZoomContentX = mouseX * newZoom / oldZoom;
			pendingZoomContentY = mouseY * newZoom / oldZoom;
			pendingZoomMouseViewX = mouseX - visible.x;
			pendingZoomMouseViewY = mouseY - visible.y;
		}
	}

	/**
	 * Scroll the viewport so the pointer and focused staff are visible, then
	 * flash-highlight the pointer. Returns false while layout/viewport extents are
	 * not ready yet so callers can retry after layout.
	 */
	boolean revealPointer() {
		final int prefW = editor.getPreferredSize().width;
		final int prefH = editor.getPreferredSize().height;
		if (prefW <= 0 || prefH <= 0) {
			return false;
		}
		if (editor.getParent() instanceof final JViewport viewport) {
			final Dimension extent = viewport.getExtentSize();
			if (extent.width <= 0 || extent.height <= 0) {
				return false;
			}
			final Dimension viewSize = viewport.getViewSize();
			if (viewSize.width < prefW || viewSize.height < prefH) {
				viewport.setViewSize(new Dimension(Math.max(viewSize.width, prefW),
						Math.max(viewSize.height, prefH)));
			}
			ensureCursorAndFocusedStaffVisible(viewport, prefW, prefH);
		}
		editor.getScoreCursor().flashHighlight(editor.getZoom());
		return true;
	}

	void restore(final ViewportAnchor anchor, final int prefW, final int prefH) {
		if (anchor == null || anchor.focusedStaffIndex < 0 || anchor.focusedStaffIndex >= editor.getStaves().size()
				|| editor.getParent() == null) {
			return;
		}
		final StaffEditor staff = editor.getStaves().get(anchor.focusedStaffIndex);
		final int newStaffY = (int) staff.getY();
		final int visW = editor.getVisibleRect().width;
		final int visH = editor.getVisibleRect().height;
		final int newViewX;
		if (anchor.barIndex >= 0) {
			final double newBarX = editor.getBarsHeaderComponent().getBarPosition(anchor.barIndex);
			newViewX = PlayHighlight.restoreViewX(anchor.viewX, anchor.oldBarX, newBarX);
		} else {
			newViewX = anchor.viewX;
		}
		final int requestedX;
		final int requestedY;
		if (!Double.isNaN(pendingZoomContentX)) {
			requestedX = (int) Math.round(pendingZoomContentX) - pendingZoomMouseViewX;
			requestedY = (int) Math.round(pendingZoomContentY) - pendingZoomMouseViewY;
			pendingZoomContentX = Double.NaN;
			pendingZoomContentY = Double.NaN;
		} else {
			requestedX = newViewX;
			requestedY = PlayHighlight.restoreViewY(anchor.yInStaff, newStaffY);
		}
		final int clampedX = Math.max(0, Math.min(requestedX, Math.max(0, prefW - visW)));
		final int clampedY = Math.max(0, Math.min(requestedY, Math.max(0, prefH - visH)));
		final Point pt = PlayHighlight.clampView(new Point(clampedX, clampedY),
				new ViewportBounds(prefW, prefH, visW, visH));
		if (editor.getParent() instanceof final JViewport viewport) {
			final Dimension viewSize = viewport.getViewSize();
			if (viewSize.width < prefW || viewSize.height < prefH) {
				viewport.setViewSize(new Dimension(Math.max(viewSize.width, prefW),
						Math.max(viewSize.height, prefH)));
			}
			final Point before = viewport.getViewPosition();
			viewport.setViewPosition(pt);
			ensureCursorAndFocusedStaffVisible(viewport, prefW, prefH);
			if (!before.equals(viewport.getViewPosition())) {
				editor.getScoreCursor().flashHighlight(editor.getZoom());
			}
		}
	}

	private boolean ensureCursorAndFocusedStaffVisible(final JViewport viewport, final int prefW, final int prefH) {
		final int focusedStaff = editor.getFocusedStaffIndex();
		final List<StaffEditor> staves = editor.getStaves();
		if (focusedStaff < 0 || focusedStaff >= staves.size()) {
			return false;
		}
		final Dimension extent = viewport.getExtentSize();
		final int viewW = Math.min(extent.width, prefW);
		final int viewH = Math.min(extent.height, prefH);
		if (viewW <= 0 || viewH <= 0) {
			return false;
		}
		final StaffEditor staff = staves.get(focusedStaff);
		final double zoom = editor.getZoom();
		final Rectangle cursorBounds = editor.getScoreCursor().getBoundsForZoom(zoom);
		final int margin = Math.max(4, (int) Math.round(zoom / 2.0));
		int viewX = viewport.getViewPosition().x;
		int viewY = viewport.getViewPosition().y;

		if (!cursorBounds.isEmpty()) {
			if (cursorBounds.x < viewX + margin) {
				viewX = cursorBounds.x - margin;
			} else if (cursorBounds.x + cursorBounds.width > viewX + viewW - margin) {
				viewX = cursorBounds.x + cursorBounds.width + margin - viewW;
			}
		}

		final int staffTop = (int) Math.floor(staff.getY());
		final int staffBottom = (int) Math.ceil(staff.getY() + staff.getHeight());
		final int targetTop;
		final int targetBottom;
		if (staffBottom - staffTop <= viewH - 2 * margin) {
			targetTop = staffTop;
			targetBottom = staffBottom;
		} else {
			targetTop = cursorBounds.isEmpty() ? staffTop : cursorBounds.y;
			targetBottom = cursorBounds.isEmpty() ? staffBottom : cursorBounds.y + cursorBounds.height;
		}
		if (targetTop < viewY + margin) {
			viewY = targetTop - margin;
		} else if (targetBottom > viewY + viewH - margin) {
			viewY = targetBottom + margin - viewH;
		}

		final int clampedX = Math.max(0, Math.min(viewX, Math.max(0, prefW - viewW)));
		final int clampedY = Math.max(0, Math.min(viewY, Math.max(0, prefH - viewH)));
		final Point point = PlayHighlight.clampView(new Point(clampedX, clampedY),
				new ViewportBounds(prefW, prefH, viewW, viewH));
		if (!point.equals(viewport.getViewPosition())) {
			viewport.setViewPosition(point);
			return true;
		}
		return false;
	}

}
