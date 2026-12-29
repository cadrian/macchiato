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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

/**
 * Compact NWC-style choice grid shown as a shortcut popup. Cells are painted
 * with a caller-supplied preview and can be navigated with the arrow keys,
 * selected with Enter or a mouse click, and cancelled with Escape.
 */
public final class InsertChoicePopup<T> {

	public interface Preview {
		void paint(Graphics2D g, int width, int height, Color foreground);
	}

	public record Choice<T>(T value, Preview preview) {
	}

	private static final Color SELECTED_BACKGROUND = new Color(60, 63, 65);

	private final List<List<Choice<T>>> rows;
	private final int cellWidth;
	private final int cellHeight;
	private final Consumer<T> onSelect;
	private final JPopupMenu popup = new JPopupMenu();
	private final GridPanel grid;
	private int selectedRow;
	private int selectedCol;

	public InsertChoicePopup(final List<List<Choice<T>>> rows, final int cellWidth, final int cellHeight,
			final Consumer<T> onSelect) {
		this.rows = rows;
		this.cellWidth = cellWidth;
		this.cellHeight = cellHeight;
		this.onSelect = onSelect;
		grid = new GridPanel();
		popup.setLayout(new BorderLayout());
		popup.setBorder(BorderFactory.createLineBorder(Color.GRAY));
		popup.add(grid);
		selectInitialCell();
		popup.addPopupMenuListener(new PopupMenuListener() {
			@Override
			public void popupMenuWillBecomeVisible(final PopupMenuEvent e) {
				SwingUtilities.invokeLater(grid::requestFocusInWindow);
			}

			@Override
			public void popupMenuWillBecomeInvisible(final PopupMenuEvent e) {
				// nothing
			}

			@Override
			public void popupMenuCanceled(final PopupMenuEvent e) {
				// nothing
			}
		});
	}

	private void selectInitialCell() {
		for (int r = 0; r < rows.size(); r++) {
			for (int c = 0; c < rows.get(r).size(); c++) {
				if (rows.get(r).get(c) != null) {
					selectedRow = r;
					selectedCol = c;
					return;
				}
			}
		}
	}

	public void show(final Component invoker) {
		if (invoker == null) {
			return;
		}
		final Component owner = SwingUtilities.getRootPane(invoker) == null ? invoker
				: SwingUtilities.getRootPane(invoker);
		final Point pointer = MouseInfo.getPointerInfo() == null ? null
				: MouseInfo.getPointerInfo().getLocation();
		final Point location;
		if (pointer == null) {
			location = new Point(0, 0);
		} else {
			location = new Point(pointer);
			SwingUtilities.convertPointFromScreen(location, owner);
			final Dimension preferred = grid.getPreferredSize();
			location.x = Math.max(0, Math.min(location.x, Math.max(0, owner.getWidth() - preferred.width)));
			location.y = Math.max(0, Math.min(location.y, Math.max(0, owner.getHeight() - preferred.height)));
		}
		popup.show(owner, location.x, location.y);
		SwingUtilities.invokeLater(grid::requestFocusInWindow);
	}

	private Choice<T> cellAt(final int row, final int col) {
		if (row < 0 || row >= rows.size()) {
			return null;
		}
		final List<Choice<T>> line = rows.get(row);
		return col < 0 || col >= line.size() ? null : line.get(col);
	}

	void moveSelection(final int dx, final int dy) {
		final int oldRow = selectedRow;
		final int oldCol = selectedCol;
		if (dx != 0) {
			final int next = selectedCol + dx;
			if (cellAt(selectedRow, next) != null) {
				selectedCol = next;
			}
		}
		if (dy != 0) {
			int row = selectedRow + dy;
			while (row >= 0 && row < rows.size()) {
				if (cellAt(row, selectedCol) != null) {
					selectedRow = row;
					break;
				}
				row += dy;
			}
		}
		repaintCells(oldRow, oldCol, selectedRow, selectedCol);
	}

	private void repaintCells(final int row1, final int col1, final int row2, final int col2) {
		grid.repaint(col1 * cellWidth, row1 * cellHeight, cellWidth, cellHeight);
		if (row1 != row2 || col1 != col2) {
			grid.repaint(col2 * cellWidth, row2 * cellHeight, cellWidth, cellHeight);
		}
	}

	int getSelectedRow() {
		return selectedRow;
	}

	int getSelectedCol() {
		return selectedCol;
	}

	T getSelectedValue() {
		final Choice<T> choice = cellAt(selectedRow, selectedCol);
		return choice == null ? null : choice.value();
	}

	void confirmSelection() {
		final T value = getSelectedValue();
		popup.setVisible(false);
		if (value != null) {
			onSelect.accept(value);
		}
	}

	JPopupMenu getPopup() {
		return popup;
	}

	private final class GridPanel extends JPanel {

		private static final long serialVersionUID = 1L;

		GridPanel() {
			setFocusable(true);
			setBackground(UIManager.getColor("Panel.background"));
			bindKeys();
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(final MouseEvent e) {
					if (!SwingUtilities.isLeftMouseButton(e)) {
						return;
					}
					final int row = e.getY() / cellHeight;
					final int col = e.getX() / cellWidth;
					if (cellAt(row, col) != null) {
						selectedRow = row;
						selectedCol = col;
						confirmSelection();
					}
				}
			});
			addMouseMotionListener(new MouseMotionAdapter() {
				@Override
				public void mouseMoved(final MouseEvent e) {
					final int row = e.getY() / cellHeight;
					final int col = e.getX() / cellWidth;
					if (cellAt(row, col) != null && (row != selectedRow || col != selectedCol)) {
						final int oldRow = selectedRow;
						final int oldCol = selectedCol;
						selectedRow = row;
						selectedCol = col;
						repaintCells(oldRow, oldCol, row, col);
					}
				}
			});
		}

		private void bindKeys() {
			bind(KeyEvent.VK_LEFT, "mpc-left", () -> moveSelection(-1, 0));
			bind(KeyEvent.VK_RIGHT, "mpc-right", () -> moveSelection(1, 0));
			bind(KeyEvent.VK_UP, "mpc-up", () -> moveSelection(0, -1));
			bind(KeyEvent.VK_DOWN, "mpc-down", () -> moveSelection(0, 1));
			bind(KeyEvent.VK_ENTER, "mpc-enter", InsertChoicePopup.this::confirmSelection);
			bind(KeyEvent.VK_ESCAPE, "mpc-escape", () -> popup.setVisible(false));
		}

		private void bind(final int keyCode, final String actionKey, final Runnable action) {
			final KeyStroke stroke = KeyStroke.getKeyStroke(keyCode, 0);
			getInputMap(JComponent.WHEN_FOCUSED).put(stroke, actionKey);
			getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, actionKey);
			popup.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, actionKey);
			final AbstractAction bound = new AbstractAction() {
				private static final long serialVersionUID = 1L;

				@Override
				public void actionPerformed(final ActionEvent e) {
					action.run();
				}
			};
			getActionMap().put(actionKey, bound);
			popup.getActionMap().put(actionKey, bound);
		}

		@Override
		public Dimension getPreferredSize() {
			int columns = 0;
			for (final List<Choice<T>> row : rows) {
				columns = Math.max(columns, row.size());
			}
			return new Dimension(columns * cellWidth, rows.size() * cellHeight);
		}

		@Override
		protected void paintComponent(final Graphics g) {
			super.paintComponent(g);
			final Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			final Color normalForeground = UIManager.getColor("Label.foreground");
			final Rectangle clip = g.getClipBounds();
			for (int r = 0; r < rows.size(); r++) {
				final List<Choice<T>> row = rows.get(r);
				for (int c = 0; c < row.size(); c++) {
					final Choice<T> choice = row.get(c);
					if (choice == null) {
						continue;
					}
					final Rectangle bounds = new Rectangle(c * cellWidth, r * cellHeight, cellWidth, cellHeight);
					if (clip != null && !clip.intersects(bounds)) {
						continue;
					}
					final boolean selected = r == selectedRow && c == selectedCol;
					if (selected) {
						g2.setColor(SELECTED_BACKGROUND);
						g2.fill(bounds);
					}
					final Graphics2D cellGraphics = (Graphics2D) g2.create();
					cellGraphics.translate(bounds.x, bounds.y);
					choice.preview().paint(cellGraphics, cellWidth, cellHeight,
							selected ? Color.WHITE : normalForeground);
					cellGraphics.dispose();
				}
			}
			g2.dispose();
		}
	}

}
