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
package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;

public class EditMenu extends JMenu {

	private static final long serialVersionUID = 8929592041754681236L;

	private final JMenuItem undoItem;
	private final JMenuItem redoItem;
	private final JMenuItem cutItem;
	private final JMenuItem copyItem;
	private final JMenuItem pasteItem;
	private final JMenuItem removeChordNoteItem;
	private final JCheckBoxMenuItem beamItem;
	private final JCheckBoxMenuItem tripletItem;
	private final JMenuItem findItem;
	private final JMenuItem findNextItem;
	private final JMenuItem findPreviousItem;
	private final JMenuItem gotoItem;
	private final JMenuItem lyricsItem;
	private final JMenuItem propertiesItem;

	EditMenu(final ApplicationContext context) {
		super("Edit");
		setMnemonic(KeyEvent.VK_E);

		undoItem = new JMenuItem("Undo", KeyEvent.VK_U);
		undoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK));
		undoItem.addActionListener(e -> context.getEditActions().undo());
		undoItem.setEnabled(false);
		add(undoItem);
		redoItem = new JMenuItem("Redo", KeyEvent.VK_R);
		redoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK));
		redoItem.addActionListener(e -> context.getEditActions().redo());
		redoItem.setEnabled(false);
		add(redoItem);

		addSeparator();

		cutItem = new JMenuItem("Cut", KeyEvent.VK_T);
		cutItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK));
		cutItem.addActionListener(e -> context.getEditActions().cut());
		cutItem.setEnabled(false);
		add(cutItem);
		copyItem = new JMenuItem("Copy", KeyEvent.VK_C);
		copyItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK));
		copyItem.addActionListener(e -> context.getEditActions().copy());
		copyItem.setEnabled(false);
		add(copyItem);
		pasteItem = new JMenuItem("Paste", KeyEvent.VK_P);
		pasteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK));
		pasteItem.addActionListener(e -> context.getEditActions().paste());
		pasteItem.setEnabled(false);
		add(pasteItem);

		addSeparator();

		removeChordNoteItem = new JMenuItem("Remove Chord Note", KeyEvent.VK_M);
		removeChordNoteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, InputEvent.CTRL_DOWN_MASK));
		removeChordNoteItem.addActionListener(e -> context.getEditActions().removeChordNote());
		removeChordNoteItem.setEnabled(false);
		add(removeChordNoteItem);
		beamItem = new JCheckBoxMenuItem("Beam", false);
		beamItem.setMnemonic(KeyEvent.VK_B);
		beamItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK));
		beamItem.addActionListener(e -> context.getEditActions().setBeam(beamItem.isSelected()));
		beamItem.setEnabled(false);
		add(beamItem);
		tripletItem = new JCheckBoxMenuItem("Triplet", false);
		tripletItem.setMnemonic(KeyEvent.VK_T);
		tripletItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK));
		tripletItem.addActionListener(e -> context.getEditActions().setTriplet(tripletItem.isSelected()));
		tripletItem.setEnabled(false);
		add(tripletItem);

		addSeparator();

		findItem = new JMenuItem("Find…", KeyEvent.VK_F);
		findItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK));
		findItem.addActionListener(e -> context.getEditActions().find());
		findItem.setEnabled(false);
		add(findItem);
		findNextItem = new JMenuItem("Find Next…", KeyEvent.VK_N);
		findNextItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
		findNextItem.addActionListener(e -> context.getEditActions().findNext());
		findNextItem.setEnabled(false);
		add(findNextItem);
		findPreviousItem = new JMenuItem("Find Previous…", KeyEvent.VK_V);
		findPreviousItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK));
		findPreviousItem.addActionListener(e -> context.getEditActions().findPrevious());
		findPreviousItem.setEnabled(false);
		add(findPreviousItem);
		gotoItem = new JMenuItem("Goto…", KeyEvent.VK_G);
		gotoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK));
		gotoItem.addActionListener(e -> context.getEditActions().gotoBar());
		gotoItem.setEnabled(false);
		add(gotoItem);

		addSeparator();

		lyricsItem = new JMenuItem("Lyrics…", KeyEvent.VK_L);
		lyricsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
		lyricsItem.addActionListener(e -> context.getEditActions().showLyricsEditor());
		lyricsItem.setEnabled(false);
		add(lyricsItem);
		propertiesItem = new JMenuItem("Properties…", KeyEvent.VK_P);
		propertiesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.ALT_DOWN_MASK));
		propertiesItem.addActionListener(e -> context.getEditActions().showProperties());
		propertiesItem.setEnabled(false);
		add(propertiesItem);
	}

	public JMenuItem getUndoItem() {
		return undoItem;
	}

	public JMenuItem getRedoItem() {
		return redoItem;
	}

	public JMenuItem getCutItem() {
		return cutItem;
	}

	public JMenuItem getCopyItem() {
		return copyItem;
	}

	public JMenuItem getPasteItem() {
		return pasteItem;
	}

	public JMenuItem getRemoveChordNoteItem() {
		return removeChordNoteItem;
	}

	public JCheckBoxMenuItem getBeamItem() {
		return beamItem;
	}

	public JCheckBoxMenuItem getTripletItem() {
		return tripletItem;
	}

	public JMenuItem getFindItem() {
		return findItem;
	}

	public JMenuItem getFindNextItem() {
		return findNextItem;
	}

	public JMenuItem getFindPreviousItem() {
		return findPreviousItem;
	}

	public JMenuItem getGotoItem() {
		return gotoItem;
	}

	public JMenuItem getLyricsItem() {
		return lyricsItem;
	}

	public JMenuItem getPropertiesItem() {
		return propertiesItem;
	}

}
