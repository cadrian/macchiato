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
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;

class Cursor {

	private final ApplicationContext context;
	private final ScoreEditor scoreEditor;
	private final Timer blinkTimer;
	private final MusicFont musicFont;

	private final AtomicBoolean viewerMode = new AtomicBoolean();
	private boolean visible = true;
	private volatile int pos = 0;

	// Last known rendering coordinates
	private double lastX = 0;
	private double lastY = 0;
	private double lastZoom = 1.0;

	private final Rectangle currentBounds = new Rectangle();

	Cursor(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
		musicFont = context.getMusicFont();
		blinkTimer = new Timer(500, this::toggleVisibility);
	}

	void start() {
		blinkTimer.start();
	}

	public void setViewerMode(final boolean viewerMode) {
		this.viewerMode.set(viewerMode);
		repaintCurrentBounds();
	}

	public void setPos(final int pos) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> setPos(pos));
			return;
		}

		if (this.pos != pos) {
			final Rectangle oldBounds = new Rectangle(currentBounds);
			this.pos = pos;
			// Compute the new rectangle
			final Rectangle newBounds = computeBounds(lastX, lastY, this.pos, lastZoom);

			// Invalidation of both old and new zones for accurate repaint
			if (!oldBounds.isEmpty() && !newBounds.isEmpty()) {
				scoreEditor.repaint(oldBounds.union(newBounds));
			} else {
				scoreEditor.repaint();
			}

			visible = true;
			blinkTimer.restart();
		}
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

	private Rectangle computeBounds(final double x, final double y, final int targetPos, final double zoom) {
		final int posx = (int) (x + .5);
		final int posy = (int) (y - .5 - EditorUtils.getPosition(targetPos + 4, musicFont, zoom));

		final Font font = musicFont.getFont(zoom);
		final double staffSpace = font.getSize2D() / 4.0;
		final int height = Math.max(1, (int) Math.round(staffSpace));
		final int width = Math.max(2, (int) Math.round(height / 3.0));

		return new Rectangle(posx - width / 2, posy - height / 2, width, height);
	}

	public void draw(final Graphics2D g2, final double x, final double y, final double zoom) {
		lastX = x;
		lastY = y;
		lastZoom = zoom;

		if (viewerMode.get() || !visible) {
			return;
		}

		currentBounds.setBounds(computeBounds(x, y, pos, zoom));

		final Graphics2D gs = (Graphics2D) g2.create();

		final Color bgColor = scoreEditor.getBackground();
		gs.setXORMode(bgColor);
		gs.setColor(Color.BLACK);
		gs.fill(currentBounds);

		gs.dispose();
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

	public void up() {
		setPos(pos + 1);
	}

	public void down() {
		setPos(pos - 1);
	}
}