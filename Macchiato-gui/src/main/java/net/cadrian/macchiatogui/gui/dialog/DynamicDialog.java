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

import java.awt.Window;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class DynamicDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<DynamicStyle>> style;
	private final JCheckBox customVelocity = new JCheckBox("Custom note velocity");
	private final JSpinner velocity = DialogSupport.intSpinner(DynamicStyle.mf.velocity, 0, 127, 1);
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Dynamic existing;

	public DynamicDialog(final Window parent, final Dynamic existing) {
		this(parent, existing, 0f);
	}

	public DynamicDialog(final Window parent, final Dynamic existing, final float initialPosition) {
		super(parent, "Dynamic");
		this.existing = existing;

		style = DialogSupport.enumCombo(DynamicStyle.values(), Enum::name);
		if (existing == null) {
			DialogSupport.select(style, DynamicStyle.mf);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			if (!existing.isDefaultVelocity()) {
				customVelocity.setSelected(true);
				velocity.setValue(existing.getVelocity());
			} else {
				velocity.setValue(existing.getStyle().velocity);
			}
			placement.load(existing);
			visibility.load(existing);
		}
		customVelocity.addActionListener(e -> velocity.setEnabled(customVelocity.isSelected()));
		velocity.setEnabled(customVelocity.isSelected());

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addWide(customVelocity);
		form.addRow("Velocity", velocity);
		addTab("Dynamic", form);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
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
			result.setVelocity(((Number) velocity.getValue()).intValue());
		}
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
