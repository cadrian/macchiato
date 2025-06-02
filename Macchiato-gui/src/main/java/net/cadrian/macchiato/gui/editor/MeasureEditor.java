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

import javax.swing.SwingUtilities;

import net.cadrian.macchiato.gui.editor.element.BarElement;

public class MeasureEditor {

	private final List<MeasureElement> elements = new ArrayList<>();
	private BarElement closingBar = null;
	private final StaffEditor staffEditor;
	private int width;
	private int height;
	private double preferredWidth;

	MeasureEditor(final StaffEditor staffEditor) {
		this.staffEditor = staffEditor;
	}

	public int getWidth() {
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

	public int getElementsCount() {
		return elements.size();
	}

	public MeasureElement getElement(final int index) {
		return elements.get(index);
	}

	public void addElement(final MeasureElement element) {
		elements.add(element);
		refresh();
	}

	public void removeElement(final MeasureElement element) {
		elements.remove(element);
		refresh();
	}

	public BarElement getClosingBar() {
		return closingBar;
	}

	public double getClosingBarWidth(final double zoom) {
		return closingBar == null ? 0 : closingBar.getGlyphWidth(zoom);
	}

	public void setClosingBar(final BarElement closingBar) {
		this.closingBar = closingBar;
		refresh();
	}

	private void refresh() {
		SwingUtilities.invokeLater(() -> {
			final double oldPreferredWidth = preferredWidth;
			final double zoom = staffEditor.getScoreEditor().getZoom();
			preferredWidth = elements.stream().mapToDouble(e -> e.getPreferredWidth(zoom)).sum()
					+ (closingBar == null ? 0 : closingBar.getPreferredWidth(zoom));
			if (preferredWidth != oldPreferredWidth) {
				staffEditor.preferredWidthChanged(this, preferredWidth);
			}
			staffEditor.getScoreEditor().invalidate();
			staffEditor.getScoreEditor().repaint();
		});
	}

	void draw(final Graphics2D g2, final int x, final int y, final double zoom) {
		double currentX = x;
		final double currentY = y;
		final double width = getWidth();
		for (final MeasureElement element : elements) {
			final Graphics2D g2e = (Graphics2D) g2.create();
			element.draw(g2e, currentX, currentY, width + x - currentX, zoom);
			g2e.dispose();
			currentX += element.getPreferredWidth(zoom);
		}

		if (closingBar != null) {
			final Graphics2D g2e = (Graphics2D) g2.create();
			closingBar.draw(g2e, x + getWidth() - closingBar.getGlyphWidth(zoom), currentY, width + x - currentX, zoom);
			g2e.dispose();
		}
	}

}
