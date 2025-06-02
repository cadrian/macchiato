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

import javax.swing.JComponent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.KeyActions;
import net.cadrian.macchiato.gui.menu.FileMenu;
import net.cadrian.macchiato.gui.menu.MainMenuBar;

public class ScoreEditor extends JComponent {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreEditor.class);

	private static final long serialVersionUID = 4176582520170180662L;

	private final List<StaffEditor> staves = new ArrayList<>();
	private final List<Integer> barWidths = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;
	private final KeyActions keyActions;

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

		setFocusedStaff(nextFocus);

		revalidate();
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

		int y = 0;
		for (final StaffEditor staff : staves) {
			if (clip.intersects(staff.getBounds())) {
				final Graphics2D gs = (Graphics2D) g2.create();
				gs.setClip(staff.getBounds());
				gs.translate(0, y);
				staff.paint(gs);
			}
			y += staff.getHeight();
		}

		g2.dispose();
	}

	void preferredWidthChanged(final StaffEditor staffEditor, final int index, final double preferredBarWidth) {
		double barWidth = preferredBarWidth;
		for (final StaffEditor staff : staves) {
			if (staff != staffEditor) {
				if (index < staff.getMeasureCount()) {
					barWidth = Math.max(barWidth, staff.getMeasure(index).getPreferredWidth());
				}
			}
		}
		final int finalBarWidth = (int) (barWidth + .5);
		for (final StaffEditor staff : staves) {
			if (index < staff.getMeasureCount()) {
				staff.getMeasure(index).setWidth(finalBarWidth);
			}
			while (barWidths.size() <= index) {
				barWidths.add(0);
			}
			barWidths.set(index, finalBarWidth);
		}
	}

	void computePreferredSize() {
		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staffEditor : staves) {
			final Dimension size = staffEditor.getPreferredSize();
			preferredWidth = Math.max(preferredWidth, size.width);
			preferredHeight += size.height;
		}
		int y = 0;
		final int w = barWidths.stream().mapToInt(Integer::intValue).sum();
		for (final StaffEditor staffEditor : staves) {
			final Dimension size = staffEditor.getPreferredSize();
			staffEditor.setBounds(0, y, w, size.height);
			y += size.height;
			final int nb = Math.min(barWidths.size(), staffEditor.getMeasureCount());
			for (int b = 0; b < nb; b++) {
				staffEditor.getMeasure(b).setWidth(barWidths.get(b));
			}
		}
		setPreferredSize(new Dimension(preferredWidth, preferredHeight));
		setSize(w, preferredHeight);

		for (final StaffEditor staffEditor : staves) {
			staffEditor.revalidate();
			staffEditor.repaint();
		}
		revalidate();
		repaint();
	}

	public double getZoom() {
		return zoom;
	}

}
