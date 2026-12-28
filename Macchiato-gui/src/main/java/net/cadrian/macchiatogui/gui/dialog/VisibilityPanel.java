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

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class VisibilityPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private record VisibilityOption(Visibility value, String label) {
		@Override
		public String toString() {
			return label;
		}
	}

	private static final VisibilityOption[] VISIBILITY_OPTIONS = {
			new VisibilityOption(Visibility.DEFAULT, "Default"),
			new VisibilityOption(Visibility.ALWAYS, "Always"),
			new VisibilityOption(Visibility.TOP_STAFF, "On Top Staff"),
			new VisibilityOption(Visibility.SINGLE_STAFF_PRINTS, "Single Staff Prints"),
			new VisibilityOption(Visibility.MULTI_STAFF_PRINTS, "Multi Staff Prints"),
			new VisibilityOption(Visibility.NEVER, "Never") };

	private final JComboBox<VisibilityOption> visibility;
	private final ColorSwatchCombo color;

	public VisibilityPanel() {
		setLayout(new GridBagLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);

		add(new JLabel("Show on printed page"), gbc);
		visibility = new JComboBox<>(VISIBILITY_OPTIONS);
		gbc.gridx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		add(visibility, gbc);

		gbc.gridx = 0;
		gbc.gridy++;
		gbc.fill = GridBagConstraints.NONE;
		gbc.weightx = 0.0;
		add(new JLabel("Item color"), gbc);
		color = new ColorSwatchCombo();
		gbc.gridx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		add(color, gbc);
	}

	public void load(final VisibleElement element) {
		load(element.getVisibility(), element.getColor());
	}

	public void load(final Visibility visibilityValue, final String colorValue) {
		final Visibility target = visibilityValue == null ? Visibility.DEFAULT : visibilityValue;
		VisibilityOption visibilityOption = VISIBILITY_OPTIONS[0];
		for (final VisibilityOption option : VISIBILITY_OPTIONS) {
			if (option.value() == target) {
				visibilityOption = option;
				break;
			}
		}
		visibility.setSelectedItem(visibilityOption);
		color.selectColor(colorValue);
	}

	public void applyTo(final VisibleElement element) {
		element.setVisibility(getVisibility());
		element.setColor(getColor());
	}

	public Visibility getVisibility() {
		final VisibilityOption selected = (VisibilityOption) visibility.getSelectedItem();
		return selected == null ? Visibility.DEFAULT : selected.value();
	}

	public String getColor() {
		return color.getColor();
	}

}
