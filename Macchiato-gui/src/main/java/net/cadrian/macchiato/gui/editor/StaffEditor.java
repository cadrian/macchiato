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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

import net.cadrian.macchiato.context.ApplicationContext;

public class StaffEditor extends JComponent {

	private static final long serialVersionUID = 8590042817490304612L;

	private boolean focused;

	private final ApplicationContext context;
	private final List<BarEditor> bars = new ArrayList<>();
	private final NoteEditor noteEditor;

	private int preferredWidth;

	StaffEditor(final ApplicationContext context, final NoteEditor noteEditor) {
		this.context = context;
		this.noteEditor = noteEditor;
		setLayout(null);
		setOpaque(true);
		setFocusable(true);
	}

	public BarEditor addBar() {
		final BarEditor bar = new BarEditor(context, this);
		preferredWidth += bar.getPreferredWidth();
		bars.add(bar);
		revalidate();
		return bar;
	}

	public int getBarCount() {
		return bars.size();
	}

	public BarEditor getBar(final int index) {
		return bars.get(index);
	}

	public boolean isFocused() {
		return focused;
	}

	void setFocused(final boolean focused) {
		this.focused = focused;
	}

	@Override
	protected void paintComponent(final Graphics g) {
		super.paintComponent(g);

		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		if (focused) {
			g2.setColor(Color.white);
			g2.fillRect(clip.x, clip.y, clip.width, clip.height);
			g2.setColor(Color.blue);
		} else {
			g2.setColor(Color.black);
		}

		final Stroke stroke = new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10.0f);
		g2.setStroke(stroke);

		// Draw the 5 lines of the staff
		final int staffHeight = getHeight();
		final int lineSpacing = staffHeight / 6; // 5 lines, so 6 spaces
		for (int i = 0; i < 5; i++) {
			final int y = lineSpacing * (i + 1);
			if (clip.y <= y && clip.y + clip.height >= y) {
				g2.drawLine(0, y, getWidth(), y);
			}
		}

		// Draw the bars
		int x = 0;
		final int clipmax = clip.x + clip.width;
		for (final BarEditor bar : bars) {
			final int barWidth = bar.getWidth();
			if (x + barWidth >= clip.x) {
				if (x > clipmax) {
					break; // Stop if the bar is outside the visible area
				}
				final Graphics2D barG2 = (Graphics2D) g2.create();
				barG2.translate(x, 0); // Move to the next bar position
				bar.draw(barG2);
				barG2.dispose();
			}
			x += barWidth;
		}

		g2.dispose();
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(preferredWidth, 100); // TODO: Adjust height based on content
	}

	void preferredWidthChanged(final BarEditor barEditor, final int preferredBarWidth) {
		final int index = bars.indexOf(barEditor);
		if (index >= 0) {
			noteEditor.preferredWidthChanged(this, index, preferredBarWidth);
		}
		// recompute preferredWidth
		preferredWidth = bars.stream().mapToInt(BarEditor::getPreferredWidth).sum();
		noteEditor.computePreferredSize();
	}

}
