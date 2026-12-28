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

import javax.swing.JComboBox;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.DynamicVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class DynamicVarianceDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<DynamicVarianceStyle>> style;
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final DynamicVariance existing;

	public DynamicVarianceDialog(final Window parent, final DynamicVariance existing) {
		this(parent, existing, 0f);
	}

	public DynamicVarianceDialog(final Window parent, final DynamicVariance existing, final float initialPosition) {
		super(parent, "Dynamic Variance");
		this.existing = existing;

		style = DialogSupport.enumCombo(DynamicVarianceStyle.values(), DynamicVarianceStyle::getLabel);
		if (existing == null) {
			DialogSupport.select(style, DynamicVarianceStyle.CRESCENDO);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			placement.load(existing);
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		addTab("Dynamic Variance", form);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public DynamicVariance getElement() {
		final DynamicVariance result = new DynamicVariance();
		result.setStyle(DialogSupport.selected(style));
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
