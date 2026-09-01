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

import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.KeyActions;
import net.cadrian.macchiatogui.gui.editor.PlayHighlight.PlayStart;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.gui.menu.FileMenu;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.nwc.model.Score;

public class ScoreEditor extends JComponent implements Scrollable {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditor.class);

	private static final long serialVersionUID = 4176582520170180662L;

	private final Score score;

	private final StaffHeader staffHeader;
	private final List<StaffEditor> staves = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;
	private final KeyActions keyActions;

	private final AtomicBoolean computingPreferredSize = new AtomicBoolean();
	private final AtomicBoolean triggerComputePreferredSize = new AtomicBoolean();
	private final AtomicBoolean lockComputePreferredSize = new AtomicBoolean();

	private final AtomicBoolean viewerMode = new AtomicBoolean();
	private final AtomicBoolean layeringMode = new AtomicBoolean();

	private final AtomicBoolean playFlushScheduled = new AtomicBoolean();
	private final ConcurrentLinkedQueue<Long> pendingPlayTimes = new ConcurrentLinkedQueue<>();

	public static final double DEFAULT_ZOOM = 35.0;
	private final double zoom = DEFAULT_ZOOM;

	private final class KeyActionsImpl implements KeyActions {

		@Override
		public void previousStaff() {
			if (focusedStaff > 0) {
				setFocusedStaff(focusedStaff - 1);
			} else {
				setFocusedStaff(staves.size() - 1);
			}
		}

		@Override
		public void nextStaff() {
			if (focusedStaff < staves.size() - 1) {
				setFocusedStaff(focusedStaff + 1);
			} else {
				setFocusedStaff(0);
			}
		}

	}

	public ScoreEditor(final String name, final Score score, final ApplicationContext context,
			final MainMenuBar menubar) {
		this.context = context;
		this.score = score;
		keyActions = new KeyActionsImpl();

		if (score != null) {
			new NoteEditorBuider(context, this).fillEditor(score);
		}

		setName(name);
		setLayout(null);
		setBackground(ThemeColor.EDITOR_INACTIVE_BACKGROUND.getColor());
		setForeground(ThemeColor.INACTIVE_STAFF.getColor());
		setOpaque(true);
		setFocusable(true);
		setPreferredSize(new Dimension(0, 0));

		staffHeader = new StaffHeader(context, this);

		addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(final KeyEvent e) {
				context.onKeyPressed(e.getKeyCode(), e.getModifiersEx());
			}
		});

		addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(final FocusEvent e) {
				LOGGER.debug("Focused editor: {}", name);
				context.setKeyActions(keyActions);
				final FileMenu fileMenu = menubar.getFileMenu();
				fileMenu.getSaveItem().setEnabled(true);
				fileMenu.getSaveAsItem().setEnabled(true);
			}
		});
	}

	public Score getScore() {
		return score;
	}

	/**
	 * Anchor for viewport restoration after relayout. Captures focused staff index,
	 * Y offset within that staff, and bar-pinning data.
	 */
	private static final class ViewportAnchor {
		final int focusedStaffIndex;
		final int yInStaff;
		final int viewX;
		final int barIndex;
		final double oldBarX;

		ViewportAnchor(final int focusedStaffIndex, final int yInStaff, final int viewX, final int barIndex,
				final double oldBarX) {
			this.focusedStaffIndex = focusedStaffIndex;
			this.yInStaff = yInStaff;
			this.viewX = viewX;
			this.barIndex = barIndex;
			this.oldBarX = oldBarX;
		}
	}

	private void setFocusedStaff(final int index) {
		if (focusedStaff >= 0 && focusedStaff < staves.size()) {
			staves.get(focusedStaff).setFocused(false);
		}
		focusedStaff = index;
		staves.get(index).setFocused(true);
		repaint();
	}

	public void setFocusedStaff(final StaffEditor staffEditor) {
		final int index = staves.indexOf(staffEditor);
		if (index >= 0) {
			setFocusedStaff(index);
		}
	}

	@Override
	public void addNotify() {
		super.addNotify();
		requestFocusInWindow();
		repaint();
	}

	public StaffEditor addStaff() {
		final StaffEditor result = new StaffEditor(context, this);

		final int nextFocus = staves.size();
		result.setIndex(nextFocus);
		staves.add(result);

		SwingUtilities.invokeLater(() -> {
			setFocusedStaff(nextFocus);
			computePreferredSize();
		});
		return result;
	}

	/**
	 * Compute the maximum reminder strip width across all staves at the given
	 * viewX.
	 */
	int maxReminderWidth(final double viewX) {
		int maxW = 0;
		for (final StaffEditor staff : staves) {
			final double w = staff.reminderWidthAt(viewX, zoom);
			if (w > maxW) {
				maxW = (int) Math.ceil(w);
			}
		}
		return maxW;
	}

	@Override
	protected void paintComponent(final Graphics g) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		g2.setColor(getBackground());
		if (clip != null) {
			g2.fillRect(clip.x, clip.y, clip.width, clip.height);
		} else {
			g2.fillRect(0, 0, getWidth(), getHeight());
		}

		// Y-cull: skip header if its band misses clip
		final double hY = staffHeader.getY();
		final int hH = staffHeader.getHeight();
		if (clip == null || hY < clip.y + clip.height && hY + hH > clip.y) {
			staffHeader.drawBackground(g2);
		}

		boolean layered = false;
		for (final StaffEditor staff : staves) {
			final double sY = staff.getY();
			final int sH = staff.getHeight();
			if (clip == null || sY < clip.y + clip.height && sY + sH > clip.y) {
				final Graphics2D gs = (Graphics2D) g2.create();
				try {
					staff.drawBackground(gs, !layered);
				} catch (final RuntimeException e) {
					LOGGER.error("error drawing score", e);
				}
				gs.dispose();
			}
			layered = staff.isLayeredWithNext();
		}

		final ScoreDrawContext sdc = new ScoreDrawContext();
		if (clip == null || hY < clip.y + clip.height && hY + hH > clip.y) {
			staffHeader.drawContent(g2, sdc);
		}
		for (final StaffEditor staff : staves) {
			final double sY = staff.getY();
			final int sH = staff.getHeight();
			if (clip == null || sY < clip.y + clip.height && sY + sH > clip.y) {
				try {
					staff.drawContent(g2, sdc);
				} catch (final RuntimeException e) {
					LOGGER.error("error drawing score", e);
				}
			}
		}

		final Rectangle visible = getVisibleRect();
		if (visible != null) {
			layered = false;
			for (final StaffEditor staff : staves) {
				final double sY = staff.getY();
				final int sH = staff.getHeight();
				if (!layered && (clip == null || sY < clip.y + clip.height && sY + sH > clip.y)) {
					try {
						staff.drawReminderOverlay(g2, visible.x, zoom);
					} catch (final RuntimeException e) {
						LOGGER.error("error drawing score", e);
					}
				}
				layered = staff.isLayeredWithNext();
			}
		}

		g2.dispose();
	}

	// -- Scrollable --
	// Lets the editor stretch to fill the viewport width when the score is
	// narrower than the window (matching NWC, which doesn't bound the staff's
	// row to its actual content on the right), while still scrolling normally
	// once the score is wider than the viewport.

	@Override
	public Dimension getPreferredScrollableViewportSize() {
		return getPreferredSize();
	}

	@Override
	public boolean getScrollableTracksViewportWidth() {
		final Container parent = getParent();
		return parent == null || parent.getWidth() > getPreferredSize().width;
	}

	@Override
	public boolean getScrollableTracksViewportHeight() {
		return false;
	}

	@Override
	public int getScrollableUnitIncrement(final Rectangle visibleRect, final int orientation, final int direction) {
		return (int) zoom;
	}

	@Override
	public int getScrollableBlockIncrement(final Rectangle visibleRect, final int orientation, final int direction) {
		return orientation == SwingConstants.HORIZONTAL ? visibleRect.width : visibleRect.height;
	}

	private ViewportAnchor snapshotViewportAnchor() {
		final Rectangle visible = getVisibleRect();
		if (visible == null || visible.width <= 0 || visible.height <= 0 || getParent() == null) {
			return null;
		}
		final int focusedStaffIndex = focusedStaff;
		int yInStaff = 0;
		if (focusedStaffIndex >= 0 && focusedStaffIndex < staves.size()) {
			final StaffEditor staff = staves.get(focusedStaffIndex);
			yInStaff = Math.max(0, visible.y - (int) staff.getY());
		}
		final List<Double> bars = staffHeader.barPositions;
		final int barIndex = PlayHighlight.pickBarIndex(bars, visible.x, visible.width);
		double oldBarX = 0.0;
		if (barIndex >= 0 && barIndex < (bars != null ? bars.size() : 0)) {
			oldBarX = bars.get(barIndex);
		}
		return new ViewportAnchor(focusedStaffIndex, yInStaff, visible.x, barIndex, oldBarX);
	}

	private void restoreViewport(final ViewportAnchor anchor, final int prefW, final int prefH) {
		if (anchor == null || anchor.focusedStaffIndex < 0 || anchor.focusedStaffIndex >= staves.size()
				|| getParent() == null) {
			return;
		}
		final StaffEditor staff = staves.get(anchor.focusedStaffIndex);
		final int newStaffY = (int) staff.getY();
		final int visW = getVisibleRect().width;
		final int visH = getVisibleRect().height;
		final int newViewX;
		if (anchor.barIndex >= 0) {
			final double newBarX = staffHeader.getBarPosition(anchor.barIndex);
			newViewX = PlayHighlight.restoreViewX(anchor.viewX, anchor.oldBarX, newBarX);
		} else {
			newViewX = anchor.viewX;
		}
		final int clampedX = Math.max(0, Math.min(newViewX, Math.max(0, prefW - visW)));
		final int clampedY = Math.max(0,
				Math.min(PlayHighlight.restoreViewY(anchor.yInStaff, newStaffY), Math.max(0, prefH - visH)));
		final java.awt.Point pt = PlayHighlight.clampView(clampedX, clampedY, prefW, prefH, visW, visH);
		if (getParent() instanceof final javax.swing.JViewport viewport) {
			viewport.setViewPosition(pt);
		}
	}

	void computePreferredSize() {
		if (lockComputePreferredSize.get() || computingPreferredSize.getAndSet(true)) {
			triggerComputePreferredSize.set(true);
			return; // Avoid too many calls
		}

		SwingUtilities.invokeLater(() -> {
			LOGGER.debug("computePreferredSize");
			triggerComputePreferredSize.set(false);
			final ScoreLayout layout = new ScoreLayout(this, staffHeader, staves, zoom);
			final ViewportAnchor anchor = snapshotViewportAnchor();
			layout.solve(0, 0);
			layout.setSizes(0, 0);
			SwingUtilities.invokeLater(() -> {
				revalidate();
				final Rectangle visible = getVisibleRect();
				if (visible != null && visible.width > 0 && visible.height > 0 && getParent() != null) {
					final Dimension pref = getPreferredSize();
					restoreViewport(anchor, pref.width, pref.height);
				}
				repaint();
				SwingUtilities.invokeLater(() -> {
					computingPreferredSize.set(false);
					if (triggerComputePreferredSize.get()) {
						computePreferredSize();
					}
				});
			});
		});
	}

	public double getZoom() {
		return zoom;
	}

	public void lockCompute() {
		lockComputePreferredSize.set(true);
	}

	public void unlockCompute() {
		lockComputePreferredSize.set(false);
		SwingUtilities.invokeLater(() -> {
			computePreferredSize();
		});
	}

	public void refreshToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		toolBarActions.setViewerMode(viewerMode.get());
		toolBarActions.setLayeringMode(layeringMode.get());
		for (final StaffEditor staff : staves) {
			staff.refreshToolBar();
		}
	}

	public boolean refreshFromToolBar() {
		final ToolBarActions toolBarActions = context.getToolBarActions();
		boolean changed = false;
		final boolean tbViewerMode = toolBarActions.isViewerMode();
		if (viewerMode.get() != tbViewerMode) {
			viewerMode.set(tbViewerMode);
			changed = true;
		}
		final boolean tbLayeringMode = toolBarActions.isLayeringMode();
		if (layeringMode.get() != tbLayeringMode) {
			layeringMode.set(tbLayeringMode);
			changed = true;
		}
		for (final StaffEditor staff : staves) {
			final boolean c = staff.refreshFromToolBar();
			changed |= c;
		}
		if (changed) {
			SwingUtilities.invokeLater(this::computePreferredSize);
		}
		return changed;
	}

	public void playingAt(final long time) {
		pendingPlayTimes.add(time);
		if (playFlushScheduled.compareAndSet(false, true)) {
			SwingUtilities.invokeLater(this::flushPlaying);
		}
	}

	private void flushPlaying() {
		try {
			Rectangle union = null;
			final List<PlayStart> started = new ArrayList<>();
			Long t;
			while ((t = pendingPlayTimes.poll()) != null) {
				for (final StaffEditor staff : staves) {
					final Rectangle dirty = staff.applyPlayingAt(t, started);
					union = PlayHighlight.union(union, dirty);
				}
			}

			if (union != null && union.width > 0 && union.height > 0) {
				final PlayStart anchor = PlayHighlight.longest(started);
				final Rectangle visible = getVisibleRect();
				final int reminderW = maxReminderWidth(visible != null ? visible.x : 0);

				boolean didScroll = false;

				final JScrollPane scrollPane = getEnclosingScrollPane();
				final boolean isUserScrolling = scrollPane != null
						&& scrollPane.getHorizontalScrollBar().getValueIsAdjusting();
				if (!isUserScrolling && PlayHighlight.shouldJump(anchor, visible, reminderW)) {
					final int prefW = getPreferredSize().width;
					final int visW = visible.width;
					final int newViewX = PlayHighlight.advancedViewX(visible, reminderW);
					final int clampedX = Math.max(0, Math.min(newViewX, Math.max(0, prefW - visW)));
					final Point pt = PlayHighlight.clampView(clampedX, visible.y, prefW, getPreferredSize().height,
							visW, visible.height);
					if (getParent() instanceof final JViewport viewport) {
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
					repaint(union);
				}
			}
		} finally {
			SwingUtilities.invokeLater(() -> {
				Toolkit.getDefaultToolkit().sync();
				playFlushScheduled.set(false);
			});
		}
	}

	public void stopPlaying() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::stopPlaying);
			return;
		}
		Rectangle union = null;
		for (final StaffEditor staff : staves) {
			final Rectangle dirty = staff.stopPlaying();
			union = PlayHighlight.union(union, dirty);
		}
		if (union != null && union.width > 0 && union.height > 0) {
			repaint(union);
		}
	}

	private JScrollPane getEnclosingScrollPane() {
		if (getParent() instanceof final JViewport viewport) {
			if (viewport.getParent() instanceof final JScrollPane scrollPane) {
				return scrollPane;
			}
		}
		// Alternative via SwingUtilities si la hiérarchie est plus complexe :
		return (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, this);
	}

}
