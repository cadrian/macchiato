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

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

/**
 * Queues playback highlight timestamps on the EDT, unions dirty rectangles,
 * optionally auto-scrolls the viewport, and clears highlight state on stop.
 */
final class PlaybackHighlightController {

	private final ScoreEditor editor;
	private final AtomicBoolean playFlushScheduled = new AtomicBoolean();
	private final ConcurrentLinkedQueue<Long> pendingPlayTimes = new ConcurrentLinkedQueue<>();

	PlaybackHighlightController(final ScoreEditor editor) {
		this.editor = editor;
	}

	void playingAt(final long time) {
		pendingPlayTimes.add(time);
		if (playFlushScheduled.compareAndSet(false, true)) {
			SwingUtilities.invokeLater(this::flushPlaying);
		}
	}

	private void flushPlaying() {
		try {
			Rectangle union = null;
			final List<PlayHighlight.PlayStart> started = new ArrayList<>();
			Long t;
			while ((t = pendingPlayTimes.poll()) != null) {
				for (final StaffEditor staff : editor.getStaves()) {
					final Rectangle dirty = staff.applyPlayingAt(t, started);
					union = PlayHighlight.union(union, dirty);
				}
			}

			if (union != null && union.width > 0 && union.height > 0) {
				final PlayHighlight.PlayStart anchor = PlayHighlight.longest(started);
				final Rectangle visible = editor.getVisibleRect();
				final int reminderW = editor.maxReminderWidth(visible != null ? visible.x : 0);

				boolean didScroll = false;

				final JScrollPane scrollPane = getEnclosingScrollPane();
				final boolean isUserScrolling = scrollPane != null
						&& scrollPane.getHorizontalScrollBar().getValueIsAdjusting();
				if (!isUserScrolling && PlayHighlight.shouldJump(anchor, visible, reminderW)) {
					final int prefW = editor.getPreferredSize().width;
					final int visW = visible.width;
					final int newViewX = PlayHighlight.advancedViewX(visible, reminderW);
					final int clampedX = Math.max(0, Math.min(newViewX, Math.max(0, prefW - visW)));
					final Point pt = PlayHighlight.clampView(new Point(clampedX, visible.y),
							new ViewportBounds(prefW, editor.getPreferredSize().height, visW, visible.height));
					if (editor.getParent() instanceof final JViewport viewport) {
						final Point pt0 = viewport.getViewPosition();
						if (!pt0.equals(pt)) {
							viewport.setViewPosition(pt);
							didScroll = true;
						}
					}
				}

				// If not scrolled, repaint the dirty region.
				// Otherwise, setViewPosition() already triggered a global repaint.
				if (!didScroll) {
					editor.repaint(union);
				}
			}
		} finally {
			SwingUtilities.invokeLater(() -> {
				java.awt.Toolkit.getDefaultToolkit().sync();
				playFlushScheduled.set(false);
			});
		}
	}

	void stopPlaying() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::stopPlaying);
			return;
		}
		Rectangle union = null;
		for (final StaffEditor staff : editor.getStaves()) {
			final Rectangle dirty = staff.stopPlaying();
			union = PlayHighlight.union(union, dirty);
		}
		if (union != null && union.width > 0 && union.height > 0) {
			editor.repaint(union);
		}
	}

	private JScrollPane getEnclosingScrollPane() {
		if (editor.getParent() instanceof final JViewport viewport) {
			if (viewport.getParent() instanceof final JScrollPane scrollPane) {
				return scrollPane;
			}
		}
		return (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, editor);
	}

}
