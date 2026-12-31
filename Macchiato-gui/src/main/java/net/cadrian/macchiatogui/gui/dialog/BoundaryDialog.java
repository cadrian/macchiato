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
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class BoundaryDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<BoundaryStyle>> style;
	private final JSpinner width = createGapWidthSpinner();
	private final JCheckBox systemConnections = new JCheckBox("Connect system bracket/brace across gap");
	private final JCheckBox newPage = new JCheckBox("Start at top of new page");
	private final JSpinner upper = DialogSupport.intSpinner(0, 0, 1000, 1);
	private final JSpinner lower = DialogSupport.intSpinner(0, 0, 1000, 1);
	private final VisibilityPanel visibility = new VisibilityPanel();

	public BoundaryDialog(final Window parent, final Boundary existing) {
		super(parent, "Boundary Change");
		style = DialogSupport.enumCombo(BoundaryStyle.values(), BoundaryStyle::getLabel);
		if (existing == null) {
			DialogSupport.select(style, BoundaryStyle.COLLAPSE);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			width.setValue(existing.getWidth() / 100.0);
			systemConnections.setSelected(existing.isSystemConnections());
			newPage.setSelected(existing.isNewPage());
			upper.setValue(existing.getUpper());
			lower.setValue(existing.getLower());
			visibility.load(existing);
		}
		style.addActionListener(e -> updateFieldState());
		updateFieldState();

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addRow("Gap width", width);
		form.addRow("System connections", systemConnections);
		form.addRow("New page", newPage);
		form.addRow("Upper", upper);
		form.addRow("Lower", lower);
		addTab("Boundary", form);
		addTab("Visibility", visibility);
	}

	private static JSpinner createGapWidthSpinner() {
		final JSpinner spinner = new JSpinner(new GapWidthModel(2.0));
		spinner.setEditor(new JSpinner.NumberEditor(spinner, "0.00"));
		return spinner;
	}

	private void updateFieldState() {
		final BoundaryStyle selected = DialogSupport.selected(style);
		width.setEnabled(selected == BoundaryStyle.GAP);
		systemConnections.setEnabled(selected == BoundaryStyle.GAP);
		newPage.setEnabled(selected == BoundaryStyle.NEW_SYSTEM);
		upper.setEnabled(selected == BoundaryStyle.NEW_SIZE);
		lower.setEnabled(selected == BoundaryStyle.NEW_SIZE);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Boundary getElement() {
		final Boundary result = new Boundary();
		result.setStyle(DialogSupport.selected(style));
		result.setWidth((int) Math.round(((Number) width.getValue()).doubleValue() * 100.0));
		result.setSystemConnections(systemConnections.isSelected());
		result.setNewPage(newPage.isSelected());
		result.setUpper(((Number) upper.getValue()).intValue());
		result.setLower(((Number) lower.getValue()).intValue());
		visibility.applyTo(result);
		return result;
	}


	private static final class GapWidthModel extends SpinnerNumberModel {
		private static final long serialVersionUID = 1L;

		GapWidthModel(final double value) {
			super(value, 0.05, 1000.0, 0.5);
		}

		@Override
		public Object getNextValue() {
			final double value = ((Number) getValue()).doubleValue();
			double next = Math.ceil(value / 0.5) * 0.5;
			if (next <= value + 1e-9) {
				next += 0.5;
			}
			return Math.min(1000.0, next);
		}

		@Override
		public Object getPreviousValue() {
			final double value = ((Number) getValue()).doubleValue();
			if (value <= 0.05 + 1e-9) {
				return null;
			}
			double previous = Math.floor(value / 0.5) * 0.5;
			if (previous >= value - 1e-9) {
				previous -= 0.5;
			}
			return previous < 0.05 ? 0.05 : previous;
		}
	}

}
