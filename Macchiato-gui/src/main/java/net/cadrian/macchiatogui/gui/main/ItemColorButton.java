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
package net.cadrian.macchiatogui.gui.main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.util.function.Consumer;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.UIManager;

/**
 * Compact NWC-style item color button: dashed rectangle icon opening a popup
 * menu of color choices (old colored square + label).
 */
public class ItemColorButton extends JButton {

	private static final long serialVersionUID = 1L;

	private final ColorIcon icon = new ColorIcon();
	private String selectedColor;
	private Consumer<String> selectionHandler;

	public ItemColorButton() {
		super();
		setIcon(icon);
		setToolTipText("Item Color");
		setFocusable(false);
		setMargin(new Insets(2, 2, 2, 2));
		setPreferredSize(new Dimension(26, 32));
		addActionListener(e -> showPopup());
	}

	public void setSelectionHandler(final Consumer<String> handler) {
		selectionHandler = handler;
	}

	public void selectColor(final String colorValue) {
		selectedColor = normalizeColor(colorValue);
		icon.setFillColor(selectedColor == null ? null : ThemeColor.highlight(selectedColor).getColor());
		repaint();
	}

	public static String normalizeColor(final String colorValue) {
		if (colorValue == null || colorValue.isEmpty() || "Default".equals(colorValue)) {
			return null;
		}
		return colorValue.startsWith("Highlight ") ? colorValue.substring("Highlight ".length()) : colorValue;
	}

	private void showPopup() {
		final JPopupMenu popup = new JPopupMenu();
		popup.add(createMenuItem(null, "Default"));
		for (int i = 1; i <= 7; i++) {
			popup.add(createMenuItem(Integer.toString(i), "Highlight " + i));
		}
		popup.show(this, 0, getHeight());
	}

	private JMenuItem createMenuItem(final String value, final String label) {
		final Color color = value == null ? UIManager.getColor("Label.foreground") : ThemeColor.highlight(value).getColor();
		final JMenuItem item = new JMenuItem(label, new ColorSquareIcon(color));
		item.addActionListener(e -> {
			if (selectionHandler != null) {
				selectionHandler.accept(value);
			}
		});
		return item;
	}

	private static final class ColorSquareIcon implements Icon {
		private static final int SIZE = 12;
		private final Color color;

		ColorSquareIcon(final Color color) {
			this.color = color;
		}

		@Override
		public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
			g.setColor(color == null ? Color.BLACK : color);
			g.fillRect(x, y, SIZE, SIZE);
			g.setColor(Color.GRAY);
			g.drawRect(x, y, SIZE - 1, SIZE - 1);
		}

		@Override
		public int getIconWidth() {
			return SIZE;
		}

		@Override
		public int getIconHeight() {
			return SIZE;
		}
	}

	private static final class ColorIcon implements Icon {
		private static final int WIDTH = 20;
		private static final int HEIGHT = 20;
		private Color fillColor;

		void setFillColor(final Color fillColor) {
			this.fillColor = fillColor;
		}

		@Override
		public void paintIcon(final Component c, final Graphics g, final int x, final int y) {
			final Graphics2D g2 = (Graphics2D) g.create();
			try {
				if (fillColor != null) {
					g2.setColor(fillColor);
					g2.fillRect(x + 2, y + 4, WIDTH - 3, HEIGHT - 7);
				}
				g2.setColor(c != null && !c.isEnabled() ? UIManager.getColor("Button.disabledText") : c.getForeground());
				g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
						new float[] { 2f, 2f }, 0f));
				g2.drawRect(x + 1, y + 3, WIDTH - 2, HEIGHT - 6);
			} finally {
				g2.dispose();
			}
		}

		@Override
		public int getIconWidth() {
			return WIDTH;
		}

		@Override
		public int getIconHeight() {
			return HEIGHT;
		}
	}

}
