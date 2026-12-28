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
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import net.cadrian.macchiatogui.nwc.model.SustainPedal;

public class SustainPedalDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JRadioButton down = new JRadioButton("Down", true);
	private final JRadioButton released = new JRadioButton("Released");

	private boolean ok;

	public SustainPedalDialog(final Window parent) {
		this(parent, null);
	}

	public SustainPedalDialog(final Window parent, final SustainPedal.Status initial) {
		super(parent, "Sustain Pedal", ModalityType.APPLICATION_MODAL);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		if (initial == SustainPedal.Status.Released) {
			released.setSelected(true);
		}

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		final JPanel style = new JPanel(new GridLayout(1, 2, 8, 4));
		style.setBorder(BorderFactory.createTitledBorder("Style"));
		final ButtonGroup group = new ButtonGroup();
		group.add(down);
		group.add(released);
		style.add(down);
		style.add(released);

		content.add(style, BorderLayout.CENTER);
		content.add(createButtons(), BorderLayout.SOUTH);

		setContentPane(content);
		pack();
		setLocationRelativeTo(parent);
	}

	private JPanel createButtons() {
		final JPanel panel = new JPanel();
		final JButton okButton = new JButton("OK");
		final JButton cancelButton = new JButton("Cancel");
		okButton.addActionListener(e -> {
			ok = true;
			dispose();
		});
		cancelButton.addActionListener(e -> dispose());
		panel.add(okButton);
		panel.add(cancelButton);
		return panel;
	}

	public boolean showDialog() {
		setVisible(true);
		return ok;
	}

	public SustainPedal.Status getStatus() {
		return released.isSelected() ? SustainPedal.Status.Released : SustainPedal.Status.Down;
	}

}