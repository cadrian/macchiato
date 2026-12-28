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
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class DynamicDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<DynamicStyle>> style;
	private final JCheckBox customVelocity = new JCheckBox("Custom Note Velocity");
	private final JSpinner velocity = DialogSupport.intSpinner(DynamicStyle.mf.velocity, 0, 127, 1);
	private final JCheckBox changeVolume = new JCheckBox("Change Channel Volume");
	private final JSpinner volume = DialogSupport.intSpinner(127, 0, 127, 1);
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Dynamic existing;

	public DynamicDialog(final Window parent, final Dynamic existing) {
		this(parent, existing, 0f);
	}

	public DynamicDialog(final Window parent, final Dynamic existing, final float initialPosition) {
		super(parent, "Dynamic");
		this.existing = existing;

		style = DialogSupport.enumCombo(DynamicStyle.values(), DynamicStyle::getLabel);
		if (existing == null) {
			DialogSupport.select(style, DynamicStyle.mf);
			velocity.setValue(DynamicStyle.mf.velocity);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			velocity.setValue(existing.isVelocityOverridden() ? existing.getVelocityOverride()
					: existing.getStyle().velocity);
			customVelocity.setSelected(existing.isVelocityOverridden());
			if (existing.isVolumeOverridden()) {
				changeVolume.setSelected(true);
				volume.setValue(existing.getVolumeOverride());
			}
			placement.load(existing);
			visibility.load(existing);
		}
		style.addActionListener(e -> {
			if (!customVelocity.isSelected()) {
				final DynamicStyle selected = DialogSupport.selected(style);
				if (selected != null) {
					velocity.setValue(selected.velocity);
				}
			}
		});
		customVelocity.addActionListener(e -> velocity.setEnabled(customVelocity.isSelected()));
		changeVolume.addActionListener(e -> volume.setEnabled(changeVolume.isSelected()));
		velocity.setEnabled(customVelocity.isSelected());
		volume.setEnabled(changeVolume.isSelected());

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addWide(createAdvancedPanel());
		addTab("Dynamic", form);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	private JPanel createAdvancedPanel() {
		final JPanel panel = new JPanel(new GridBagLayout());
		panel.setBorder(BorderFactory.createTitledBorder("Advanced Settings"));
		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);
		gbc.gridy = 0;
		gbc.gridx = 0;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		panel.add(customVelocity, gbc);
		gbc.gridx = 1;
		gbc.weightx = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		panel.add(velocity, gbc);
		gbc.gridy = 1;
		gbc.gridx = 0;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		panel.add(changeVolume, gbc);
		gbc.gridx = 1;
		gbc.weightx = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		panel.add(volume, gbc);
		return panel;
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Dynamic getElement() {
		final Dynamic result = new Dynamic();
		result.setStyle(DialogSupport.selected(style));
		if (customVelocity.isSelected()) {
			result.setVelocityOverride(((Number) velocity.getValue()).intValue());
		}
		if (changeVolume.isSelected()) {
			result.setVolumeOverride(((Number) volume.getValue()).intValue());
		}
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
