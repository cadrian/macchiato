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
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.RenderingHints;
import java.util.function.Consumer;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;

/**
 * Compact notehead selector button opening the notehead shape menu.
 */
public class NoteheadButton extends JButton {

	private static final long serialVersionUID = 1L;

	private final MusicFont musicFont;
	private final NoteheadIcon icon;
	private Consumer<NoteheadShape> selectionHandler;
	private Runnable popupAction;
	private NoteheadShape selectedShape = NoteheadShape.STANDARD;

	public NoteheadButton(final ApplicationContext context) {
		super();
		musicFont = context.getMusicFont();
		icon = new NoteheadIcon(musicFont, selectedShape);
		setIcon(icon);
		setToolTipText("Notehead (Q)");
		setFocusable(false);
		setMargin(new Insets(2, 2, 2, 2));
		setPreferredSize(new Dimension(26, 32));
		addActionListener(e -> showPopup());
	}

	public void setSelectionHandler(final Consumer<NoteheadShape> handler) {
		selectionHandler = handler;
	}

	public void setPopupAction(final Runnable action) {
		popupAction = action;
	}

	public void selectShape(final NoteheadShape shape) {
		selectedShape = shape == null ? NoteheadShape.STANDARD : shape;
		icon.setShape(selectedShape);
		repaint();
	}

	public void showMenu() {
		showPopup();
	}

	private void showPopup() {
		if (popupAction != null) {
			popupAction.run();
			return;
		}
		final JPopupMenu popup = new JPopupMenu();
		for (final NoteheadShape shape : NoteheadShape.values()) {
			final JMenuItem item = new JMenuItem(shape.getLabel(), new NoteheadIcon(musicFont, shape));
			setMnemonic(item, shape);
			item.addActionListener(e -> {
				if (selectionHandler != null) {
					selectionHandler.accept(shape);
				}
				popup.setVisible(false);
				MenuSelectionManager.defaultManager().clearSelectedPath();
			});
			popup.add(item);
		}
		final KeyEventDispatcher dispatcher = e -> dispatchPopupKey(popup, e);
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(dispatcher);
		popup.addPopupMenuListener(new PopupMenuListener() {
			@Override
			public void popupMenuWillBecomeVisible(final PopupMenuEvent e) {
			}

			@Override
			public void popupMenuWillBecomeInvisible(final PopupMenuEvent e) {
				KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(dispatcher);
			}

			@Override
			public void popupMenuCanceled(final PopupMenuEvent e) {
			}
		});
		popup.show(this, 0, getHeight());
		selectPopupIndex(popup, Math.max(0, selectedShape.ordinal()));
	}

	private static void setMnemonic(final JMenuItem item, final NoteheadShape shape) {
		item.setMnemonic(shape.getMnemonic());
		final String label = shape.getLabel();
		final int index = label.toLowerCase().indexOf(Character.toLowerCase(shape.getMnemonic()));
		if (index >= 0) {
			item.setDisplayedMnemonicIndex(index);
		}
	}

	private static void selectPopupIndex(final JPopupMenu popup, final int requested) {
		final int count = popup.getComponentCount();
		if (count > 0) {
			final int index = Math.max(0, Math.min(count - 1, requested));
			MenuSelectionManager.defaultManager().setSelectedPath(
					new MenuElement[] { popup, (MenuElement) popup.getComponent(index) });
		}
	}

	private static int selectedPopupIndex(final JPopupMenu popup) {
		final MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
		if (path.length > 0) {
			final Component last = path[path.length - 1].getComponent();
			for (int i = 0; i < popup.getComponentCount(); i++) {
				if (popup.getComponent(i) == last) {
					return i;
				}
			}
		}
		return -1;
	}

	private boolean dispatchPopupKey(final JPopupMenu popup, final KeyEvent e) {
		if (e.getID() != KeyEvent.KEY_PRESSED || !popup.isShowing()) {
			return false;
		}
		final int count = popup.getComponentCount();
		if (count == 0) {
			return false;
		}
		final int current = selectedPopupIndex(popup);
		switch (e.getKeyCode()) {
		case KeyEvent.VK_DOWN:
			selectPopupIndex(popup, current < 0 ? 0 : (current + 1) % count);
			return true;
		case KeyEvent.VK_UP:
			selectPopupIndex(popup, current < 0 ? count - 1 : (current + count - 1) % count);
			return true;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_SPACE: {
			final int index = current < 0 ? 0 : current;
			final Component item = popup.getComponent(index);
			if (item instanceof final JMenuItem menuItem) {
				menuItem.doClick();
			}
			return true;
		}
		case KeyEvent.VK_ESCAPE:
			popup.setVisible(false);
			MenuSelectionManager.defaultManager().clearSelectedPath();
			return true;
		default:
			break;
		}
		final char ch = Character.toUpperCase(e.getKeyChar());
		if (Character.isLetterOrDigit(ch)) {
			for (int i = 0; i < count; i++) {
				if (popup.getComponent(i) instanceof final JMenuItem item
						&& Character.toUpperCase((char) item.getMnemonic()) == ch) {
					item.doClick();
					return true;
				}
			}
		}
		return true;
	}


}
