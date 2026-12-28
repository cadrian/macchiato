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

import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class ClefDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<ClefType>> type;
	private final JComboBox<LabeledValue<ClefOctaveShift>> octaveShift;
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Clef existing;

	public ClefDialog(final Window parent, final Clef existing) {
		super(parent, "Clef");
		this.existing = existing;

		type = DialogSupport.enumCombo(ClefType.values(), DialogSupport::humanize);
		octaveShift = DialogSupport.enumCombo(ClefOctaveShift.values(), DialogSupport::humanize);
		if (existing == null) {
			DialogSupport.select(type, ClefType.TREBLE);
			DialogSupport.select(octaveShift, ClefOctaveShift.NONE);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(type, existing.getType());
			DialogSupport.select(octaveShift, existing.getOctaveShift());
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Clef type", type);
		form.addRow("Octave shift", octaveShift);
		addTab("Clef", form);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Clef getElement() {
		final Clef result = new Clef();
		result.setType(DialogSupport.selected(type));
		result.setOctaveShift(DialogSupport.selected(octaveShift));
		visibility.applyTo(result);
		if (existing != null) {
			DialogSupport.copyUneditedPlacement(existing, result);
		}
		return result;
	}

}
