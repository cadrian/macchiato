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
 *
 */
package net.cadrian.macchiato.gui.editor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.GuiActions;

public class NoteEditor extends JComponent {

	private static final long serialVersionUID = 4176582520170180662L;

	private final List<StaffEditor> staves = new ArrayList<>();
	private int focusedStaff;

	private final ApplicationContext context;

	public NoteEditor(final ApplicationContext context) {
		this.context = context;
		setLayout(null);
		setBackground(Color.lightGray);
		setForeground(Color.black);
		setOpaque(true);
		setFocusable(true);
		setPreferredSize(new Dimension(1000, 1000));

		addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(final KeyEvent e) {
				context.onKeyPressed(e.getKeyCode(), new GuiActions() {
					@Override
					public void previousStaff() {
						if (focusedStaff > 0) {
							setFocusedStaff(focusedStaff - 1);
						}
					}

					@Override
					public void nextStaff() {
						if (focusedStaff < staves.size() - 1) {
							setFocusedStaff(focusedStaff + 1);
						}
					}
				});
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

	@Override
	public void addNotify() {
		super.addNotify();
		requestFocusInWindow();
		repaint();
	}

	public void addStaff(final StaffEditor staff) {
		final int nextFocus = staves.size();
		staves.add(staff);

		int preferredWidth = 0;
		int preferredHeight = 0;
		for (final StaffEditor staffEditor : staves) {
			final Dimension size = staffEditor.getPreferredSize();
			preferredWidth = Math.max(preferredWidth, size.width);
			preferredHeight += size.height;
		}
		setPreferredSize(new Dimension(preferredWidth, preferredHeight));

		setFocusedStaff(nextFocus);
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
			staff.setBounds(0, staves.indexOf(staff) * 100, getWidth(), 100);
			if (clip.intersects(staff.getBounds())) {
				final Graphics2D gs = (Graphics2D) g2.create();
				gs.setClip(staff.getBounds());
				gs.translate(0, staves.indexOf(staff) * 100);
				staff.paint(gs);
			}
		}
	}

}
