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

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;

import javax.swing.JViewport;

/**
 * A viewport that paints the sticky clef/key reminder overlay after the score
 * content. The overlay is drawn here (not in {@link ScoreEditor#paintComponent})
 * so it stays viewport-fixed and is never copied by the viewport's blit scroll.
 */
public class ScoreReminderViewport extends JViewport {

	private static final long serialVersionUID = 1L;

	@Override
	public void paint(final Graphics g) {
		super.paint(g);
		final Component view = getView();
		if (view instanceof final ScoreEditor editor) {
			final Point viewPosition = getViewPosition();
			final Graphics2D g2 = (Graphics2D) g.create();
			try {
				g2.translate(-viewPosition.x, -viewPosition.y);
				editor.paintReminderOverlay(g2);
			} finally {
				g2.dispose();
			}
		}
	}

}
