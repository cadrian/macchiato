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
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.Ending;

public class SpecialEndingDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final JCheckBox[] endings = new JCheckBox[8];
	private final JCheckBox closedBracket = new JCheckBox("Closed ending");
	private final JCheckBox nwcCompat = new JCheckBox("NWC compatibility");
	private final SpinnerNumberModel bracketHeight = new SpinnerNumberModel(4, 0, 100, 1);
	private final SpinnerNumberModel verticalOffset = new SpinnerNumberModel(0, -100, 100, 1);
	private final JTextField text = new JTextField();

	private final Ending existing;
	private boolean ok;

	public SpecialEndingDialog(final Window parent, final Ending existing) {
		super(parent, "Special Ending", ModalityType.APPLICATION_MODAL);
		this.existing = existing;

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		final JPanel content = new JPanel(new BorderLayout(0, 8));
		content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		content.add(createEndingsPanel(), BorderLayout.NORTH);
		content.add(createBracketPanel(), BorderLayout.CENTER);
		content.add(createButtons(), BorderLayout.SOUTH);

		setContentPane(content);
		pack();
		setLocationRelativeTo(parent);

		load(existing);
	}

	private JPanel createEndingsPanel() {
		final JPanel panel = new JPanel(new GridLayout(4, 2, 8, 4));
		panel.setBorder(BorderFactory.createTitledBorder("Ending"));
		final String[] labels = { "1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "Default (D.S./D.C.)" };
		for (int i = 0; i < endings.length; i++) {
			endings[i] = new JCheckBox(labels[i]);
			panel.add(endings[i]);
		}
		return panel;
	}

	private JPanel createBracketPanel() {
		final JPanel panel = new JPanel();
		panel.setBorder(BorderFactory.createTitledBorder("Bracket"));
		panel.setLayout(new GridLayout(5, 2, 8, 4));
		panel.add(new JLabel("Bracket height"));
		panel.add(new JSpinner(bracketHeight));
		panel.add(new JLabel("Vertical offset"));
		panel.add(new JSpinner(verticalOffset));
		panel.add(new JLabel("Text"));
		panel.add(text);
		panel.add(closedBracket);
		panel.add(nwcCompat);
		return panel;
	}

	private JPanel createButtons() {
		final JPanel panel = new JPanel();
		final JButton okButton = new JButton("OK");
		final JButton cancelButton = new JButton("Cancel");
		okButton.addActionListener(e -> apply());
		cancelButton.addActionListener(e -> dispose());
		panel.add(okButton);
		panel.add(cancelButton);
		return panel;
	}

	private void load(final Ending ending) {
		if (ending == null) {
			return;
		}
		for (int i = 0; i < 7; i++) {
			endings[i].setSelected(ending.getEndings().contains(Integer.toString(i + 1)));
		}
		endings[7].setSelected(ending.getEndings().contains("D"));
		closedBracket.setSelected(ending.isClosedBracket());
		nwcCompat.setSelected(ending.isNwcCompat());
		bracketHeight.setValue(ending.getBracketHeight());
		verticalOffset.setValue(ending.getVerticalOffset());
		text.setText(ending.getText() == null ? "" : ending.getText());
	}

	private void apply() {
		final List<String> selected = selectedEndings();
		if (selected.isEmpty()) {
			JOptionPane.showMessageDialog(this, "At least one ending must be selected.", "Special Ending",
					JOptionPane.WARNING_MESSAGE);
			return;
		}
		ok = true;
		dispose();
	}

	private List<String> selectedEndings() {
		final List<String> result = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			if (endings[i].isSelected()) {
				result.add(Integer.toString(i + 1));
			}
		}
		if (endings[7].isSelected()) {
			result.add("D");
		}
		return result;
	}

	public boolean showDialog() {
		setVisible(true);
		return ok;
	}

	public Ending getEnding() {
		final Ending result = new Ending();
		result.setEndings(selectedEndings());
		result.setClosedBracket(closedBracket.isSelected());
		result.setNwcCompat(nwcCompat.isSelected());
		result.setBracketHeight(((Number) bracketHeight.getValue()).intValue());
		result.setVerticalOffset(((Number) verticalOffset.getValue()).intValue());
		final String override = text.getText().trim();
		result.setText(override.isEmpty() ? null : override);

		if (existing != null) {
			result.setVisibility(existing.getVisibility());
			result.setColor(existing.getColor());
			result.setWide(existing.isWide());
			for (int i = 0; i < existing.getPositionCount(); i++) {
				result.setPosition(i, existing.getPosition(i));
			}
		}

		return result;
	}

}