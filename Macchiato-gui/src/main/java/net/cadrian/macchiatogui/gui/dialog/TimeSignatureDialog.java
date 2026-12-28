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

import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TimeSignatureDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<TimeSig>> style;
	private final JSpinner beats;
	private final JComboBox<LabeledValue<NoteDuration>> beatValue;
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final TimeSignature existing;

	public TimeSignatureDialog(final Window parent, final TimeSignature existing) {
		super(parent, "Time Signature");
		this.existing = existing;

		style = DialogSupport.enumCombo(TimeSig.values(), DialogSupport::humanize);
		beats = DialogSupport.intSpinner(4, 1, 99, 1);
		beatValue = DialogSupport.enumCombo(NoteDuration.values(), DialogSupport::humanize);

		if (existing == null) {
			DialogSupport.select(style, TimeSig.STANDARD);
			DialogSupport.select(beatValue, NoteDuration.QUARTER);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getSig());
			beats.setValue(existing.getBeats());
			DialogSupport.select(beatValue, existing.getBeatValue());
			visibility.load(existing);
		}
		style.addActionListener(e -> updateEnabled());
		updateEnabled();

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addRow("Beats per measure", beats);
		form.addRow("Value of beat", beatValue);
		addTab("Time Signature", form);
		addTab("Visibility", visibility);
	}

	private void updateEnabled() {
		final boolean standard = DialogSupport.selected(style) == TimeSig.STANDARD;
		beats.setEnabled(standard);
		beatValue.setEnabled(standard);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public TimeSignature getElement() {
		final TimeSignature result = new TimeSignature();
		result.setSig(DialogSupport.selected(style));
		result.setBeats(((Number) beats.getValue()).intValue());
		result.setBeatValue(DialogSupport.selected(beatValue));
		visibility.applyTo(result);
		if (existing != null) {
			DialogSupport.copyUneditedPlacement(existing, result);
		}
		return result;
	}

}
