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
import javax.swing.JTextField;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TempoDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JSpinner tempo = DialogSupport.intSpinner(120, 1, 1000, 1);
	private final JComboBox<LabeledValue<NoteDuration>> base;
	private final JSpinner baseDotted = DialogSupport.intSpinner(0, 0, 2, 1);
	private final JTextField text = new JTextField();
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Tempo existing;

	public TempoDialog(final Window parent, final Tempo existing) {
		this(parent, existing, 0f);
	}

	public TempoDialog(final Window parent, final Tempo existing, final float initialPosition) {
		super(parent, "Tempo");
		this.existing = existing;

		base = DialogSupport.enumCombo(NoteDuration.values(), DialogSupport::humanize);
		if (existing == null) {
			DialogSupport.select(base, NoteDuration.QUARTER);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			tempo.setValue(existing.getTempo());
			DialogSupport.select(base, existing.getBase().getDuration());
			baseDotted.setValue(existing.getBase().getDotted());
			text.setText(existing.getText() == null ? "" : existing.getText());
			placement.load(existing);
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Tempo", tempo);
		form.addRow("Base", base);
		form.addRow("Dotted", baseDotted);
		form.addRow("Optional text expression", text);
		addTab("Tempo", form);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Tempo getElement() {
		final Tempo result = new Tempo();
		result.setTempo(((Number) tempo.getValue()).intValue());
		final Duration tempoBase = new Duration();
		if (existing != null) {
			tempoBase.setTupletDivisor(existing.getBase().getTupletDivisor());
			tempoBase.setTupletTime(existing.getBase().getTupletTime());
			tempoBase.setTupletPosition(existing.getBase().getTupletPosition());
		}
		tempoBase.setDuration(DialogSupport.selected(base));
		tempoBase.setDotted(((Number) baseDotted.getValue()).intValue());
		result.setBase(tempoBase);
		final String override = text.getText().trim();
		result.setText(override.isEmpty() ? null : override);
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
