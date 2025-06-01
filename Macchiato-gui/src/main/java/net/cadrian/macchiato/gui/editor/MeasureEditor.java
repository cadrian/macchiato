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

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeasureEditor {

	private static final Logger LOGGER = LoggerFactory.getLogger(MeasureEditor.class);

	private final List<MeasureElement> elements = new ArrayList<>();
	private final StaffEditor staffEditor;
	private int width;
	private int height;
	private double preferredWidth;

	MeasureEditor(final StaffEditor staffEditor) {
		this.staffEditor = staffEditor;
	}

	int getWidth() {
		return width;
	}

	void setWidth(final int width) {
		this.width = width;
	}

	public int getHeight() {
		return height;
	}

	public void setHeight(final int height) {
		this.height = height;
	}

	public double getPreferredWidth() {
		return preferredWidth;
	}

	public void addElement(final MeasureElement element) {
		elements.add(element);
		refresh();
		staffEditor.revalidate();
	}

	public void removeElement(final MeasureElement element) {
		elements.remove(element);
		refresh();
		staffEditor.revalidate();
	}

	private void refresh() {
		final double oldPreferredWidth = preferredWidth;
		preferredWidth = elements.stream().mapToDouble(MeasureElement::getPreferredWidth).sum();
		if (preferredWidth != oldPreferredWidth) {
			staffEditor.preferredWidthChanged(this, preferredWidth);
		}
	}

	void draw(final Graphics2D g2, final int x, final int y, final double zoom) {
		double currentX = x;
		final double currentY = y;
		for (final MeasureElement element : elements) {
			final Graphics2D g2e = (Graphics2D) g2.create();
			element.draw(g2e, currentX, currentY, zoom);
			g2e.dispose();
			currentX += element.getPreferredWidth() * zoom;
		}

		LOGGER.debug("x={} width={} y={} height={}", x, width, y, height);
		g2.drawLine(x + width, y - height / 2, x + width, y); // Draw a vertical line as an example
	}

}
