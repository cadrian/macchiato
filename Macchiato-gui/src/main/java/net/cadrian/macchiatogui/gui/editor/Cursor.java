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

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;

class Cursor {

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private final Timer blinkTimer;
	private final Timer highlightTimer;
	private final MusicFont musicFont;

	private static final int OCTAVE_STAFF_STEPS = 7;

	private final AtomicBoolean viewerMode = new AtomicBoolean();
	private boolean visible = true;
	private boolean highlighted;
	private volatile StaffEditor staff = null;
	private volatile double position = 0;
	private volatile MusicalElement elementAnchor;
	private volatile boolean afterElementAnchor;
	private volatile BarElement barAnchor;
	private volatile int pos = 0;

	private final Rectangle currentBounds = new Rectangle();

	Cursor(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
		musicFont = context.getMusicFont();
		blinkTimer = new Timer(500, this::toggleVisibility);
		highlightTimer = new Timer(600, event -> clearHighlight());
		highlightTimer.setRepeats(false);
	}

	void start() {
		blinkTimer.start();
	}

	public void setViewerMode(final boolean viewerMode) {
		this.viewerMode.set(viewerMode);
		if (viewerMode) {
			clearHighlight();
		}
		repaintCurrentBounds();
	}

	public int getPos() {
		return pos;
	}

	StaffEditor getStaff() {
		return staff;
	}

	void setPos(final int pos, final double zoom) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> setPos(pos, zoom));
			return;
		}

		if (this.pos != pos) {
			this.pos = pos;
			repaintVisible(zoom);
		}
	}

	public double getPosition() {
		if (staff == null) {
			return position;
		}
		final BarElement anchor = barAnchor;
		if (anchor != null) {
			return staff.getNextPosition(anchor.getPosition());
		}
		final MusicalElement element = elementAnchor;
		if (element != null) {
			return afterElementAnchor ? staff.getNextPosition(element.getPosition()) : element.getPosition();
		}
		return position;
	}

	void setPosition(final StaffEditor staff, final double position, final double zoom) {
		setPosition(staff, position, zoom, null);
	}

	private void setPosition(final StaffEditor staff, final double position, final double zoom,
			final BarElement anchor) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> setPosition(staff, position, zoom, anchor));
			return;
		}

		final double newPosition = staff == null ? 0 : staff.getClosestPosition(position);
		final MusicalElement newElement = anchor == null ? findElementAnchor(staff, newPosition) : null;
		final boolean newAfter = anchor == null && newElement != null
				&& Math.abs(newPosition - newElement.getPosition()) > 0.01;
		if (this.staff != staff || this.position != newPosition || barAnchor != anchor
				|| elementAnchor != newElement || afterElementAnchor != newAfter) {
			this.staff = staff;
			this.position = newPosition;
			barAnchor = anchor;
			elementAnchor = newElement;
			afterElementAnchor = newAfter;
			repaintVisible(zoom);
		}
	}

	private static MusicalElement findElementAnchor(final StaffEditor staff, final double position) {
		if (staff == null) {
			return null;
		}
		final int count = staff.getElementsCount();
		for (int i = 0; i < count; i++) {
			final MusicalElement element = staff.getElement(i);
			if (Math.abs(element.getPosition() - position) <= 0.01) {
				return element;
			}
		}
		if (count > 0) {
			final MusicalElement last = staff.getElement(count - 1);
			if (Math.abs(staff.getNextPosition(last.getPosition()) - position) <= 0.01) {
				return last;
			}
		}
		return null;
	}

	/**
	 * Restores the cursor to an exact previously recorded position without snapping
	 * it to the closest element. Used across view rebuilds, where element positions
	 * are not available yet and snapping would move the cursor to the staff start.
	 */
	void restorePosition(final StaffEditor staff, final double position, final double zoom) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> restorePosition(staff, position, zoom));
			return;
		}

		if (this.staff != staff || this.position != position || barAnchor != null || elementAnchor != null) {
			this.staff = staff;
			this.position = position;
			barAnchor = null;
			elementAnchor = null;
			afterElementAnchor = false;
			repaintVisible(zoom);
		}
	}

	void setFromClick(final StaffEditor staff, final double position, final int pos, final double zoom) {
		this.staff = staff;
		this.position = staff.getClosestCursorPosition(position, zoom);
		this.pos = pos;
		barAnchor = null;
		elementAnchor = findElementAnchor(staff, this.position);
		afterElementAnchor = elementAnchor != null
				&& Math.abs(this.position - elementAnchor.getPosition()) > 0.01;
		repaintVisible(zoom, false);
	}

	public void repaintVisible(final double zoom) {
		repaintVisible(zoom, true);
	}

	private void repaintVisible(final double zoom, final boolean scroll) {
		visible = true;
		blinkTimer.restart();
		if (scoreEditor.isRebuilding() || scoreEditor.isLayoutPending()) {
			return;
		}

		final Rectangle oldBounds = new Rectangle(currentBounds);
		final Rectangle oldPaintBounds = paintBounds(oldBounds, highlighted);
		final Rectangle newBounds = computeBounds(zoom);

		// Immediately track new bounds so rapid key repeats hold valid coordinates
		currentBounds.setBounds(newBounds);

		// 1. Ensure viewport is adjusted BEFORE issuing repaint requests
		if (scroll && scrollViewportEarly(scoreEditor, oldBounds, newBounds) && !viewerMode.get()) {
			highlighted = true;
			highlightTimer.restart();
		}

		// 2. Combine bounds safely ignoring empty initial rectangles
		Rectangle repaintBounds = combineBounds(oldPaintBounds, paintBounds(newBounds, highlighted));
		if (!viewerMode.get() && staff != null) {
			final Rectangle indicator = scoreEditor.positionIndicatorBounds(staff, pos, zoom);
			repaintBounds = repaintBounds.isEmpty() ? indicator : repaintBounds.union(indicator);
		}
		if (context.getOptions().isShowCrosshair() && !viewerMode.get() && staff != null) {
			final Rectangle crosshair = new Rectangle(0, 0, Math.max(1, scoreEditor.getWidth()),
					Math.max(1, scoreEditor.getHeight()));
			repaintBounds = repaintBounds.isEmpty() ? crosshair : repaintBounds.union(crosshair);
		}

		if (!repaintBounds.isEmpty()) {
			scoreEditor.repaint(repaintBounds);
		} else {
			scoreEditor.repaint();
		}
	}

	private Rectangle combineBounds(final Rectangle r1, final Rectangle r2) {
		if (r1 == null || r1.isEmpty()) {
			return r2 != null ? r2 : new Rectangle();
		}
		if (r2 == null || r2.isEmpty()) {
			return r1;
		}
		return r1.union(r2);
	}

	private static Rectangle paintBounds(final Rectangle bounds, final boolean highlight) {
		final Rectangle result = new Rectangle(bounds);
		if (highlight && !result.isEmpty()) {
			result.grow(16, 16);
		}
		return result;
	}

	void flashHighlight(final double zoom) {
		if (viewerMode.get()) {
			return;
		}
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> flashHighlight(zoom));
			return;
		}
		visible = true;
		blinkTimer.restart();
		final Rectangle bounds = computeBounds(zoom);
		final Rectangle oldPaint = paintBounds(currentBounds, highlighted);
		currentBounds.setBounds(bounds);
		highlighted = true;
		highlightTimer.restart();
		final Rectangle repaintBounds = combineBounds(oldPaint, paintBounds(bounds, true));
		if (!repaintBounds.isEmpty()) {
			scoreEditor.repaint(repaintBounds);
		} else {
			scoreEditor.repaint();
		}
	}

	boolean isHighlighted() {
		return highlighted;
	}

	private void clearHighlight() {
		if (highlighted) {
			scoreEditor.repaint(paintBounds(currentBounds, true));
			highlighted = false;
		}
		highlightTimer.stop();
	}

	private void toggleVisibility(final ActionEvent e) {
		visible = !visible;
		repaintCurrentBounds();
	}

	private void repaintCurrentBounds() {
		if (currentBounds.width > 0 && currentBounds.height > 0) {
			scoreEditor.repaint(currentBounds);
		} else {
			scoreEditor.repaint();
		}
	}

	Rectangle getBoundsForZoom(final double zoom) {
		return computeBounds(zoom);
	}

	private Rectangle computeBounds(final double zoom) {
		final int posy = staff == null ? 0
				: (int) (staff.getStaffPositionY(pos) - .5);

		final Font font = musicFont.getFont(zoom);
		final double staffSpace = font.getSize2D() / 4.0;
		final int height = Math.max(1, (int) Math.round(staffSpace));
		final int width = Math.max(2, (int) Math.round(height / 3.0));
		final BarElement anchor = barAnchor;
		final int left;
		if (staff == null) {
			left = -width / 2;
		} else if (anchor != null) {
			left = (int) Math.ceil(staff.getX() + anchor.getPosition() + anchor.getPreferredWidth(false, zoom)) + 1;
		} else if (position <= staff.getStartPosition()) {
			left = (int) Math.round(staff.getX() + staff.getStartPosition()) - width / 2;
		} else {
			left = (int) Math.ceil(staff.getX()
					+ staff.getCursorDisplayPosition(staff.getClosestPosition(getPosition()), zoom)) + 1;
		}

		return new Rectangle(left, posy - height / 2, width, height);
	}

	static boolean scrollViewportEarly(final JComponent editor, final Rectangle oldBounds, final Rectangle newBounds) {
		boolean jumped = false;
		if (editor.getParent() instanceof final JViewport viewport) {
			final Rectangle viewRect = viewport.getViewRect();
			int newViewX = viewRect.x;

			final int sixth = viewRect.width / 6;
			final int jump = Math.max(1, viewRect.width / 3);
			if (!oldBounds.isEmpty() && viewRect.width > 0) {
				if (newBounds.x > oldBounds.x && newBounds.x > viewRect.x + viewRect.width - sixth) {
					newViewX = newBounds.x >= viewRect.x + viewRect.width ? newBounds.x - sixth
							: viewRect.x + jump;
				} else if (newBounds.x < oldBounds.x
						&& newBounds.x + newBounds.width < viewRect.x + sixth) {
					newViewX = newBounds.x < viewRect.x ? newBounds.x - jump : viewRect.x - jump;
				}
			} else if (viewRect.width > 0 && newBounds.x > viewRect.x + viewRect.width - sixth) {
				newViewX = newBounds.x >= viewRect.x + viewRect.width ? newBounds.x - sixth : viewRect.x + jump;
			}

			newViewX = Math.max(0, Math.min(newViewX, viewport.getViewSize().width - viewRect.width));
			if (newViewX != viewRect.x) {
				viewport.setViewPosition(new Point(newViewX, viewRect.y));
				jumped = true;
			}
		}
		editor.scrollRectToVisible(newBounds);
		return jumped;
	}

	public void draw(final Graphics2D g2, final double zoom) {
		if (viewerMode.get() || (!visible && !highlighted)) {
			return;
		}

		currentBounds.setBounds(computeBounds(zoom));
		if (highlighted) {
			drawHighlight(g2, currentBounds);
		}
		if (visible || highlighted) {
			final Graphics2D marker = (Graphics2D) g2.create();
			marker.setXORMode(scoreEditor.getBackground());
			marker.setColor(Color.BLACK);
			marker.fill(currentBounds);
			marker.dispose();
		}
	}

	static void drawHighlight(final Graphics2D graphics, final Rectangle bounds) {
		final Graphics2D halo = (Graphics2D) graphics.create();
		final float centerX = (float) bounds.getCenterX();
		final float centerY = (float) bounds.getCenterY();
		halo.setPaint(new RadialGradientPaint(centerX, centerY, 16,
				new float[] { 0, 0.4f, 1 },
				new Color[] { new Color(255, 255, 220, 220), new Color(255, 190, 20, 150),
						new Color(255, 190, 20, 0) }));
		halo.fillOval((int) centerX - 16, (int) centerY - 16, 32, 32);
		halo.dispose();
	}

	public boolean refreshFromToolBar() {
		boolean changed = false;
		final ToolBarActions toolBarActions = context.getToolBarActions();
		final boolean tbViewerMode = toolBarActions.isViewerMode();
		if (viewerMode.get() != tbViewerMode) {
			viewerMode.set(tbViewerMode);
			changed = true;
		}
		return changed;
	}

	public void up(final double zoom) {
		setPos(pos + 1, zoom);
	}

	public void down(final double zoom) {
		setPos(pos - 1, zoom);
	}

	public void octaveUp(final double zoom) {
		setPos(pos + OCTAVE_STAFF_STEPS, zoom);
	}

	public void octaveDown(final double zoom) {
		setPos(pos - OCTAVE_STAFF_STEPS, zoom);
	}

	public void left(final double zoom) {
		setPosition(staff, staff.getPreviousPosition(getPosition()), zoom);
	}

	public void right(final double zoom) {
		setPosition(staff, staff.getNextPosition(getPosition()), zoom);
	}

	public void leftBar(final double zoom) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> leftBar(zoom));
			return;
		}
		final double target = staff.getPreviousBarPosition(getPosition());
		setPosition(staff, target, zoom, barBefore(target));
	}

	private BarElement barBefore(final double target) {
		final double previousPosition = staff.getPreviousPosition(target);
		for (final BarElement bar : staff.getBars()) {
			if (bar.getPosition() == previousPosition && previousPosition < target) {
				return bar;
			}
		}
		return null;
	}

	public void rightBar(final double zoom) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> rightBar(zoom));
			return;
		}
		final double currentPosition = getPosition();
		for (final BarElement bar : staff.getBars()) {
			if (bar != barAnchor && (bar.getPosition() > currentPosition
					|| bar.getPosition() == currentPosition && (barAnchor != null
							|| currentPosition > staff.getStartPosition()))) {
				setPosition(staff, staff.getNextPosition(bar.getPosition()), zoom, bar);
				return;
			}
		}
		if (barAnchor == null) {
			setPosition(staff, staff.getEndPosition(), zoom);
		}
	}

	public void home(final double zoom) {
		setPosition(staff, staff.getStartPosition(), zoom);
	}

	public void end(final double zoom) {
		setPosition(staff, staff.getEndPosition(), zoom);
	}
}