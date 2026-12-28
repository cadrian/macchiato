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
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.Ending;

public class SpecialEndingDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JCheckBox[] endings = new JCheckBox[8];
	private final JCheckBox closedBracket = new JCheckBox("Closed ending");
	private final JCheckBox nwcCompat = new JCheckBox("NWC compatibility");
	private final SpinnerNumberModel bracketHeight = new SpinnerNumberModel(4, 0, 100, 1);
	private final SpinnerNumberModel verticalOffset = new SpinnerNumberModel(0, -100, 100, 1);
	private final JTextField text = new JTextField();
	private final VisibilityPanel visibility = new VisibilityPanel();

	private final Ending existing;

	public SpecialEndingDialog(final Window parent, final Ending existing) {
		super(parent, "Special Ending");
		this.existing = existing;

		final JPanel mainPanel = createMainPanel();
		load(existing);
		addTab("Special Ending", mainPanel);
		addTab("Visibility", visibility);
	}

	private JPanel createMainPanel() {
		final JPanel panel = new JPanel(new BorderLayout(0, 8));
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		panel.add(createEndingsPanel(), BorderLayout.NORTH);
		panel.add(createBracketPanel(), BorderLayout.CENTER);
		return panel;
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
		visibility.load(ending);
	}

	@Override
	protected boolean apply() {
		final List<String> selected = selectedEndings();
		if (selected.isEmpty()) {
			JOptionPane.showMessageDialog(this, "At least one ending must be selected.", "Special Ending",
					JOptionPane.WARNING_MESSAGE);
			selectTab(0);
			return false;
		}
		return true;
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

	@Override
	public Ending getElement() {
		return getEnding();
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
		visibility.applyTo(result);

		if (existing != null) {
			result.setWide(existing.isWide());
			for (int i = 0; i < existing.getPositionCount(); i++) {
				result.setPosition(i, existing.getPosition(i));
			}
		}

		return result;
	}

}