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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import net.cadrian.macchiatogui.context.ApplicationContext;

abstract class ScoreEditorAbstractHeader extends JComponent {

	private static final long serialVersionUID = 4414357164913940682L;

	protected ApplicationContext context;
	protected final ScoreEditor scoreEditor;

	private int width;
	private int height;

	ScoreEditorAbstractHeader(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.context = context;
		this.scoreEditor = scoreEditor;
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
		final double hY = getY();
		final int hH = getHeight();
		if (clip == null || hY < clip.y + clip.height && hY + hH > clip.y) {
			drawBackground(g2, width, height);
			drawContent(g2, width, height);
		}
	}

	abstract void drawBackground(final Graphics g, int width, int height);

	abstract void drawContent(final Graphics g, int width, int height);

	@Override
	public void setPreferredSize(final Dimension preferredSize) {
		super.setPreferredSize(preferredSize);
		width = preferredSize.width;
		height = preferredSize.height;
		setBounds(0, 0, width, height);
	}

}
