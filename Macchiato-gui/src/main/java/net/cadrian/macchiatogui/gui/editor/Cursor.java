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
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;

class Cursor {

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private final Timer blinkTimer;
	private final Timer highlightTimer;
	private final MusicFont musicFont;

	private final AtomicBoolean viewerMode = new AtomicBoolean();
	private boolean visible = true;
	private boolean highlighted;
	private volatile StaffEditor staff = null;
	private volatile double position = 0;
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
		return position;
	}

	void setPosition(final StaffEditor staff, final double position, final double zoom) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> setPosition(staff, position, zoom));
			return;
		}

		final double newPosition = staff == null ? 0 : staff.getClosestPosition(position);
		if (this.staff != staff || this.position != newPosition) {
			this.staff = staff;
			this.position = newPosition;
			repaintVisible(zoom);
		}
	}

	public void repaintVisible(final double zoom) {
		visible = true;
		blinkTimer.restart();

		final Rectangle oldBounds = new Rectangle(currentBounds);
		final Rectangle oldPaintBounds = paintBounds(oldBounds, highlighted);
		final Rectangle newBounds = computeBounds(zoom);

		// Immediately track new bounds so rapid key repeats hold valid coordinates
		currentBounds.setBounds(newBounds);

		// 1. Ensure viewport is adjusted BEFORE issuing repaint requests
		if (scrollViewportEarly(scoreEditor, oldBounds, newBounds) && !viewerMode.get()) {
			highlighted = true;
			highlightTimer.restart();
		}

		// 2. Combine bounds safely ignoring empty initial rectangles
		final Rectangle repaintBounds = combineBounds(oldPaintBounds, paintBounds(newBounds, highlighted));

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

	private Rectangle computeBounds(final double zoom) {
		final double cursorX = staff == null ? 0 : staff.getClosestPosition(position);
		final double cursorY = staff == null ? 0 : staff.getStaffBottomY();

		final int posx = (int) (cursorX + .5);
		final int posy = (int) (cursorY - .5 - EditorUtils.getPosition(pos + 4, musicFont, zoom));

		final Font font = musicFont.getFont(zoom);
		final double staffSpace = font.getSize2D() / 4.0;
		final int height = Math.max(1, (int) Math.round(staffSpace));
		final int width = Math.max(2, (int) Math.round(height / 3.0));

		return new Rectangle(posx - width / 2, posy - height / 2, width, height);
	}

	static boolean scrollViewportEarly(final JComponent editor, final Rectangle oldBounds, final Rectangle newBounds) {
		boolean jumped = false;
		if (editor.getParent() instanceof final JViewport viewport) {
			final Rectangle viewRect = viewport.getViewRect();
			int newViewX = viewRect.x;

			if (!oldBounds.isEmpty() && viewRect.width > 0) {
				final int sixth = viewRect.width / 6;
				final int jump = Math.max(1, viewRect.width / 3);
				if (newBounds.x > oldBounds.x && newBounds.x > viewRect.x + viewRect.width - sixth) {
					newViewX = viewRect.x + jump;
				} else if (newBounds.x < oldBounds.x
						&& newBounds.x + newBounds.width < viewRect.x + sixth) {
					newViewX = viewRect.x - jump;
				}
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

	public void left(final double zoom) {
		setPosition(staff, staff.getPreviousPosition(position), zoom);
	}

	public void right(final double zoom) {
		setPosition(staff, staff.getNextPosition(position), zoom);
	}
}