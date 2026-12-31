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
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class FlowDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<FlowStyle>> style;
	private final JComboBox<LabeledValue<TextJustify>> justify;
	private final JSpinner position = new JSpinner(new SpinnerNumberModel(0.0, -1000.0, 1000.0, 0.5));
	private final VisibilityPanel visibility = new VisibilityPanel();

	public FlowDialog(final Window parent, final Flow existing) {
		super(parent, "Flow Direction");
		style = DialogSupport.enumCombo(FlowStyle.values(), FlowDialog::styleLabel);
		justify = DialogSupport.enumCombo(TextJustify.values(), TextJustify::toString);
		if (existing == null) {
			DialogSupport.select(style, FlowStyle.SEGNO);
			DialogSupport.select(justify, TextJustify.LEFT);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			DialogSupport.select(justify, existing.getJustify());
			position.setValue((double) existing.getPosition());
			visibility.load(existing);
		}
		final JSpinner.NumberEditor editor = new JSpinner.NumberEditor(position, "0.00");
		position.setEditor(editor);
		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addRow("Justify", justify);
		form.addRow("Position", position);
		addTab("Flow Direction", form);
		addTab("Visibility", visibility);
	}

	private static String styleLabel(final FlowStyle style) {
		return switch (style) {
		case CODA -> "Coda";
		case SEGNO -> "Segno";
		case FINE -> "Fine";
		case TO_CODA -> "To Coda";
		case DA_CAPO -> "D.C.";
		case DC_AL_CODA -> "D.C. al Coda";
		case DC_AL_FINE -> "D.C. al Fine";
		case DAL_SEGNO -> "D.S.";
		case DS_AL_CODA -> "D.S. al Coda";
		case DS_AL_FINE -> "D.S. al Fine";
		};
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Flow getElement() {
		final Flow result = new Flow();
		result.setStyle(DialogSupport.selected(style));
		result.setJustify(DialogSupport.selected(justify));
		result.setPosition(((Number) position.getValue()).floatValue());
		visibility.applyTo(result);
		return result;
	}

}
