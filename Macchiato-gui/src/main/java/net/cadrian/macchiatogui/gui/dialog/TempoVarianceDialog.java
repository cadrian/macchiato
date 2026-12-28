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
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TempoVarianceDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<TempoVarianceStyle>> style;
	private final JSpinner pause = DialogSupport.intSpinner(0, 0, 1000, 1);
	private final JComboBox<LabeledValue<TextJustify>> justify;
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final TempoVariance existing;

	public TempoVarianceDialog(final Window parent, final TempoVariance existing) {
		this(parent, existing, 0f);
	}

	public TempoVarianceDialog(final Window parent, final TempoVariance existing, final float initialPosition) {
		super(parent, "Tempo Variance");
		this.existing = existing;
		style = DialogSupport.enumCombo(TempoVarianceStyle.values(), TempoVarianceStyle::getLabel);
		justify = DialogSupport.enumCombo(TextJustify.values(), TextJustify::toString);
		if (existing == null) {
			DialogSupport.select(style, TempoVarianceStyle.ACCELERANDO);
			DialogSupport.select(justify, TextJustify.LEFT);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			pause.setValue(existing.getPause());
			DialogSupport.select(justify, existing.getJustify());
			placement.load(existing);
			visibility.load(existing);
		}
		style.addActionListener(e -> updatePauseState());
		updatePauseState();

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addRow("Pause (16th notes)", pause);
		form.addRow("Justify", justify);
		addTab("Tempo Variance", form);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	private void updatePauseState() {
		final TempoVarianceStyle selected = DialogSupport.selected(style);
		pause.setEnabled(selected != null && selected.isPauseStyle());
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public TempoVariance getElement() {
		final TempoVariance result = new TempoVariance();
		result.setStyle(DialogSupport.selected(style));
		result.setPause(((Number) pause.getValue()).intValue());
		result.setJustify(DialogSupport.selected(justify));
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
