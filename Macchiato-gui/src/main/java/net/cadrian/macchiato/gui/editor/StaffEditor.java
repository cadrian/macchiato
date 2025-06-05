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
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;

public class StaffEditor extends JComponent {

	private static final Logger LOGGER = LoggerFactory.getLogger(StaffEditor.class);

	private static final long serialVersionUID = 8590042817490304612L;

	private static final AtomicInteger ID_COUNT = new AtomicInteger();

	private final int id;
	private final ScoreEditor scoreEditor;
	private final MusicFont musicFont;
	private final Glyph staffGlyph;
	private int preferredWidth;

	private boolean focused;

	private final List<MusicalElement> elements = new ArrayList<>();

	StaffEditor(final ApplicationContext context, final ScoreEditor scoreEditor) {
		id = ID_COUNT.incrementAndGet();
		this.scoreEditor = scoreEditor;

		musicFont = context.getMusicFont();
		staffGlyph = musicFont.getGlyph("staff5LinesWide");

		setLayout(null);
		setOpaque(true);
		setFocusable(true);
	}

	public int getId() {
		return id;
	}

	public int getElementsCount() {
		return elements.size();
	}

	public MusicalElement getElement(final int index) {
		return elements.get(index);
	}

	public void addElement(final MusicalElement element) {
		elements.add(element);
		element.setStaff(this);
		refresh();
	}

	public void removeElement(final MusicalElement element) {
		elements.remove(element);
		element.setStaff(null);
		refresh();
	}

	private void refresh() {
		SwingUtilities.invokeLater(() -> {
			scoreEditor.computePreferredSize();
		});
	}

	public boolean isFocused() {
		return focused;
	}

	void setFocused(final boolean focused) {
		this.focused = focused;
	}

	ScoreEditor getScoreEditor() {
		return scoreEditor;
	}

	@Override
	protected void paintComponent(final Graphics g) {
		super.paintComponent(g);

		final Graphics2D g2 = (Graphics2D) g.create();
		final Rectangle clip = g2.getClipBounds();

		final int staffHeight = getHeight();

		LOGGER.debug("clip: x={} y={} w={} h={}", clip.x, clip.y, clip.width, clip.height);

		if (focused) {
			g2.setColor(Color.white);
			g2.fillRect(clip.x, clip.y, clip.width, clip.height);
			// g2.setColor(Color.red);
			// g2.fillRect(1, 1, getWidth() - 2, staffHeight - 2);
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

		// Draw the elements
		final int clipmax = clip.x + clip.width;
		double w = getWidth();
		for (final MusicalElement element : elements) {
			final int x = element.getPosition();
			final double elementWidth = element.getPreferredWidth(zoom);
			if (x + elementWidth >= clip.x) {
				if (x > clipmax) {
					break; // Stop if the bar is outside the visible area
				}
				final Graphics2D g2e = (Graphics2D) g2.create();
				element.draw(g2e, x, y, w, zoom);
				g2e.dispose();
				w -= elementWidth;
			}
		}

		g2.dispose();
	}

	private void drawStaff(final Graphics2D g2, final double zoom, final int y) {
		g2.setFont(musicFont.getFont(zoom));

		final String glyph = Character.toString(staffGlyph.getCharacter());
		final double dx = EditorUtils.getWidth(glyph, musicFont, zoom) - 1;

		final double width = getWidth();
		final int ws = (int) (width - dx);
		double x = 0;
		while (x < ws) {
			g2.drawString(glyph, (int) x, y);
			x += dx;
		}
		// Draw the last element just at the right position
		// zoom/10 is the hardcoded element margin.
		// TODO to change when we deal with correct notes positionning.
		int lx = (int) (getWidth() - dx - 2 - zoom / 10);
		while (lx >= x - dx) {
			g2.drawString(glyph, lx, y);
			lx -= dx;
		}
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(preferredWidth, (int) (2 * scoreEditor.getZoom() + .5));
	}

	public void setPreferredWidth(final int preferredWidth) {
		this.preferredWidth = preferredWidth;
	}

	@Override
	public String toString() {
		return "StaffEditor [id=" + id + ", scoreEditor=" + scoreEditor + ", musicFont=" + musicFont + ", staffGlyph="
				+ staffGlyph + ", preferredWidth=" + preferredWidth + ", focused=" + focused + ", elements=" + elements
				+ "]";
	}

}
