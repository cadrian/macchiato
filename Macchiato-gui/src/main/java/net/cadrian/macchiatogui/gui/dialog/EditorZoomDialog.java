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
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;

import net.cadrian.macchiatogui.gui.editor.ZoomLevels;

public class EditorZoomDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<Integer> level = new JComboBox<>();
	private boolean ok;
	private int selectedLevel;

	public EditorZoomDialog(final Window parent, final int currentLevel) {
		super(parent, "Editor Zoom", ModalityType.APPLICATION_MODAL);
		selectedLevel = ZoomLevels.clamp(currentLevel);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		for (int i = ZoomLevels.MIN; i <= ZoomLevels.MAX; i++) {
			level.addItem(i);
		}
		level.setRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(final JList<?> list, final Object value, final int index,
					final boolean isSelected, final boolean cellHasFocus) {
				final Object display = value instanceof Integer integer ? ZoomLevels.label(integer) : value;
				return super.getListCellRendererComponent(list, display, index, isSelected, cellHasFocus);
			}
		});
		level.setSelectedItem(selectedLevel);

		final FormPanel form = new FormPanel();
		form.addRow("Zoom Level:", level);

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			final Integer value = (Integer) level.getSelectedItem();
			selectedLevel = value == null ? selectedLevel : value;
			ok = true;
			dispose();
		});

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		content.add(form, BorderLayout.CENTER);
		content.add(DialogSupport.createButtonBar(okButton), BorderLayout.SOUTH);
		setContentPane(content);
		DialogSupport.bindEscapeToCancel(this, this::dispose);
		getRootPane().setDefaultButton(okButton);
	}

	public boolean showDialog() {
		pack();
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return ok;
	}

	public int getSelectedLevel() {
		return selectedLevel;
	}

}
