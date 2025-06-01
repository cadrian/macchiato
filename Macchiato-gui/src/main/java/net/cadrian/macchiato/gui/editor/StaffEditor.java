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
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;

public class StaffEditor extends JComponent {

	private static final long serialVersionUID = 8590042817490304612L;

	private boolean focused;

	private final List<MeasureEditor> measures = new ArrayList<>();
	private final ScoreEditor scoreEditor;

	private final MusicFont musicFont;
	private final Glyph staffGlyph;

	private int preferredWidth;

	StaffEditor(final ApplicationContext context, final ScoreEditor scoreEditor) {
		this.scoreEditor = scoreEditor;

		musicFont = context.getMusicFont();
		staffGlyph = musicFont.getGlyph("staff5Lines");

		setLayout(null);
		setOpaque(true);
		setFocusable(true);
	}

	public MeasureEditor addMeasure() {
		final MeasureEditor measure = new MeasureEditor(this);
		preferredWidth += measure.getPreferredWidth();
		measures.add(measure);
		revalidate();
		return measure;
	}

	public int getMeasureCount() {
		return measures.size();
	}

	public MeasureEditor getMeasure(final int index) {
		return measures.get(index);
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

		final int staffHeight = getHeight();

		if (focused) {
			g2.setColor(Color.white);
			g2.fillRect(clip.x, clip.y, clip.width, clip.height);
			g2.setColor(Color.red);
			g2.drawRect(1, 1, getWidth() - 2, staffHeight - 2);
			g2.setColor(Color.blue);
		} else {
			g2.setColor(Color.black);
		}

		final double zoom = scoreEditor.getZoom();
		final float strokeWidth = (float) (zoom / 33.0);
		final Stroke stroke = new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1.0f);
		g2.setStroke(stroke);

		// For now, centered.
		// Note that the staff lines are drawn upwards; the first line (lowest) is at y.
		// So if I want to center on the 3rd (central) line, I need that kind of math.
		// Later, we will have to adjust that to take into account the staff properties.
		final int y = staffHeight * 3 / 4;
		final Graphics2D g2s = (Graphics2D) g2.create();
		drawStaff(g2s, zoom, y);
		g2s.dispose();

		// Draw the bars
		int x = 0;
		final int clipmax = clip.x + clip.width;
		for (final MeasureEditor measure : measures) {
			measure.setHeight(staffHeight);
			final int barWidth = measure.getWidth();
			if (x + barWidth >= clip.x) {
				if (x > clipmax) {
					break; // Stop if the bar is outside the visible area
				}
				final Graphics2D g2b = (Graphics2D) g2.create();
				measure.draw(g2b, x, y, zoom);
				g2b.dispose();
			}
			x += barWidth;
		}

		g2.dispose();
	}

	private void drawStaff(final Graphics2D g2, final double zoom, final int y) {
		final double dx = staffGlyph.getWidth() * zoom / ScoreEditor.DEFAULT_ZOOM;
		double x = 0;
		g2.setFont(musicFont.getFont(zoom));
		while (x < getWidth()) {
			// here we don't round the x value, but truncate it. Make sure that there is no
			// visible gap.
			g2.drawString(String.valueOf(staffGlyph.getCharacter()), (int) x, y);
			x += dx;
		}
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(preferredWidth, (int) (2 * scoreEditor.getZoom() + .5));
	}

	void preferredWidthChanged(final MeasureEditor barEditor, final double preferredBarWidth) {
		final int index = measures.indexOf(barEditor);
		if (index >= 0) {
			scoreEditor.preferredWidthChanged(this, index, preferredBarWidth);
		}
		preferredWidth = (int) ((measures.stream().mapToDouble(MeasureEditor::getPreferredWidth).sum() + .5)
				* scoreEditor.getZoom());
		scoreEditor.computePreferredSize();
	}

}
