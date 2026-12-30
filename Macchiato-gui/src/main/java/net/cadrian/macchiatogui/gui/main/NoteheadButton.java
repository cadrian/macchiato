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

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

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
		final JPopupMenu popup = NoteheadMenu.create(musicFont, shape -> {
			if (selectionHandler != null) {
				selectionHandler.accept(shape);
			}
		});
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
		selectPopupIndex(popup, NoteheadMenu.indexOf(popup, selectedShape));
	}

	private static void selectPopupIndex(final JPopupMenu popup, final int requested) {
		int index = requested;
		if (index < 0 || index >= popup.getComponentCount()
				|| !(popup.getComponent(index) instanceof JMenuItem)) {
			index = nextSelectableIndex(popup, -1, 1);
		}
		if (index >= 0) {
			MenuSelectionManager.defaultManager().setSelectedPath(
					new MenuElement[] { popup, (JMenuItem) popup.getComponent(index) });
		}
	}

	private static int nextSelectableIndex(final JPopupMenu popup, final int current, final int step) {
		final int count = popup.getComponentCount();
		for (int offset = 1; offset <= count; offset++) {
			final int index = current < 0 ? (step > 0 ? offset - 1 : count - offset)
					: Math.floorMod(current + step * offset, count);
			final Component component = popup.getComponent(index);
			if (component instanceof final JMenuItem item && item.isEnabled()) {
				return index;
			}
		}
		return -1;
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
			selectPopupIndex(popup, nextSelectableIndex(popup, current, 1));
			return true;
		case KeyEvent.VK_UP:
			selectPopupIndex(popup, nextSelectableIndex(popup, current, -1));
			return true;
		case KeyEvent.VK_ENTER:
		case KeyEvent.VK_SPACE: {
			final int index = current < 0 ? nextSelectableIndex(popup, -1, 1) : current;
			if (index >= 0 && popup.getComponent(index) instanceof final JMenuItem menuItem) {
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
