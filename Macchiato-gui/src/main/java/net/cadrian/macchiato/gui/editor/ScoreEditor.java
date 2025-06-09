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
package net.cadrian.macchiato.gui.editor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.KeyActions;
import net.cadrian.macchiato.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiato.gui.menu.FileMenu;
import net.cadrian.macchiato.gui.menu.MainMenuBar;

public class ScoreEditor extends JComponent {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditor.class);

	private static final long serialVersionUID = 4176582520170180662L;

	private final List<StaffEditor> staves = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;
	private final KeyActions keyActions;

	private final AtomicBoolean computingPreferredSize = new AtomicBoolean();
	private final AtomicBoolean triggerComputePreferredSize = new AtomicBoolean();
	private final AtomicBoolean lockComputePreferredSize = new AtomicBoolean();

	// Default zoom is 50.0 (default staff size is twice that number => 100. That
	// will change later.)
	public static final double DEFAULT_ZOOM = 50.0;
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

	public ScoreEditor(final String name, final ApplicationContext context, final MainMenuBar menubar) {
		this.context = context;
		keyActions = new KeyActionsImpl();

		setName(name);
		setLayout(null);
		setBackground(Color.lightGray);
		setForeground(Color.black);
		setOpaque(true);
		setFocusable(true);
		setPreferredSize(new Dimension(0, 0));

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
		staves.add(result);

		SwingUtilities.invokeLater(() -> {
			setFocusedStaff(nextFocus);
			computePreferredSize();
		});
		return result;
	}

	@Override
	protected void paintComponent(final Graphics g) {
		super.paintComponent(g);

		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

		g2.setColor(getBackground());
		g2.fillRect(clip.x, clip.y, clip.width, clip.height);

		for (final StaffEditor staff : staves) {
			final Graphics2D gs = (Graphics2D) g2.create();
			try {
				staff.drawBackground(gs);
			} catch (final RuntimeException e) {
				LOGGER.error("error drawing score", e);
			}
			gs.dispose();
		}
		final ScoreDrawContext sdc = new ScoreDrawContext();
		for (final StaffEditor staff : staves) {
			final Graphics2D gs = (Graphics2D) g2.create();
			try {
				staff.drawContent(gs, sdc);
			} catch (final RuntimeException e) {
				LOGGER.error("error drawing score", e);
			}
			gs.dispose();
		}

		g2.dispose();
	}

	void computePreferredSize() {
		if (lockComputePreferredSize.get() || computingPreferredSize.getAndSet(true)) {
			triggerComputePreferredSize.set(true);
			return; // Avoid too many calls
		}

		SwingUtilities.invokeLater(() -> {
			LOGGER.debug("computePreferredSize");
			triggerComputePreferredSize.set(false);
			final ScoreLayout layout = new ScoreLayout(this, staves, zoom);
			layout.stage1(0, 0);
			layout.setSizes(0, 0);
			SwingUtilities.invokeLater(() -> {
				revalidate();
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

}
