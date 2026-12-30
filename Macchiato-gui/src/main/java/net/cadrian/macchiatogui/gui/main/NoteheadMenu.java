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
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.MenuSelectionManager;

import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;

/**
 * Builds the NWC-style notehead selector menu shared by the toolbar button and
 * the Q palette.
 */
public final class NoteheadMenu {

	private static final String SHAPE_PROPERTY = "macchiato.noteheadShape";

	private static final List<List<NoteheadShape>> SECTIONS = List.of(
			List.of(NoteheadShape.STANDARD, NoteheadShape.X, NoteheadShape.HARMONIC, NoteheadShape.BLANK),
			List.of(NoteheadShape.NON_PITCHED, NoteheadShape.DIAMOND),
			List.of(NoteheadShape.DO, NoteheadShape.RE, NoteheadShape.MI, NoteheadShape.FA, NoteheadShape.FA_ALT,
					NoteheadShape.SO, NoteheadShape.LA, NoteheadShape.TI));

	private NoteheadMenu() {
	}

	public static JPopupMenu create(final MusicFont musicFont, final Consumer<NoteheadShape> onSelect) {
		final JPopupMenu popup = new JPopupMenu();
		boolean firstSection = true;
		for (final List<NoteheadShape> section : SECTIONS) {
			if (!firstSection) {
				popup.addSeparator();
			}
			firstSection = false;
			for (final NoteheadShape shape : section) {
				final JMenuItem item = new JMenuItem(shape.getLabel(), new NoteheadIcon(musicFont, shape));
				configureMnemonic(item, shape);
				item.putClientProperty(SHAPE_PROPERTY, shape);
				item.addActionListener(e -> {
					onSelect.accept(shape);
					popup.setVisible(false);
					MenuSelectionManager.defaultManager().clearSelectedPath();
				});
				popup.add(item);
			}
		}
		return popup;
	}

	public static int indexOf(final JPopupMenu popup, final NoteheadShape shape) {
		for (int i = 0; i < popup.getComponentCount(); i++) {
			final Component component = popup.getComponent(i);
			if (component instanceof final JMenuItem item && item.getClientProperty(SHAPE_PROPERTY) == shape) {
				return i;
			}
		}
		return -1;
	}

	private static void configureMnemonic(final JMenuItem item, final NoteheadShape shape) {
		item.setMnemonic(shape.getMnemonic());
		final String label = shape.getLabel();
		final int index = label.toLowerCase().indexOf(Character.toLowerCase(shape.getMnemonic()));
		if (index >= 0) {
			item.setDisplayedMnemonicIndex(index);
		}
	}
}
