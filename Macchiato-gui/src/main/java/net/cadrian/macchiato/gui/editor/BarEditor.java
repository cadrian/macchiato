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

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import net.cadrian.macchiato.context.ApplicationContext;

public class BarEditor {

	private final ApplicationContext context;

	private final List<BarElement> elements = new ArrayList<>();
	private final StaffEditor staffEditor;
	private int width;
	private int preferredWidth;
	private boolean dirty;

	BarEditor(final ApplicationContext context, final StaffEditor staffEditor) {
		this.context = context;
		this.staffEditor = staffEditor;
	}

	int getWidth() {
		return Math.max(width, getPreferredWidth());
	}

	void setWidth(final int width) {
		this.width = Math.max(width, getPreferredWidth());
	}

	public int getPreferredWidth() {
		if (dirty) {
			refresh();
		}
		return preferredWidth;
	}

	public void addElement(final BarElement element) {
		elements.add(element);
		dirty = true;
		staffEditor.revalidate();
	}

	public void removeElement(final BarElement element) {
		elements.remove(element);
		dirty = true;
		staffEditor.revalidate();
	}

	private void refresh() {
		final int oldPreferredWidth = preferredWidth;
		preferredWidth = elements.stream().mapToInt(BarElement::getPreferredWidth).sum();
		if (preferredWidth != oldPreferredWidth) {
			staffEditor.preferredWidthChanged(this, preferredWidth);
		}
		dirty = false;
	}

	void draw(final Graphics2D g2) {
		if (dirty) {
			refresh();
		}

		int currentX = 0;
		for (final BarElement element : elements) {
			element.draw(g2, currentX, 0);
			currentX += element.getPreferredWidth();
		}

		g2.drawLine(width, 0, width, 100); // Draw a vertical line as an example
	}

}
