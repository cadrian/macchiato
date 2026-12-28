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
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JComboBox;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class KeySignatureDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private static final char[] LETTERS = { 'B', 'E', 'A', 'D', 'G', 'C', 'F' };

	private final JComboBox<LabeledValue<Tonic>> tonic;
	private final Map<Character, JComboBox<LabeledValue<Accidental>>> accidentals = new LinkedHashMap<>();
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final KeySignature existing;

	public KeySignatureDialog(final Window parent, final KeySignature existing) {
		super(parent, "Key Signature");
		this.existing = existing;

		tonic = DialogSupport.enumCombo(Tonic.values(), Enum::name);
		final FormPanel form = new FormPanel();
		form.addRow("Tonic", tonic);
		for (final char letter : LETTERS) {
			final JComboBox<LabeledValue<Accidental>> accidental = createAccidentalCombo();
			accidentals.put(letter, accidental);
			form.addRow(Character.toString(letter), accidental);
		}

		if (existing == null) {
			DialogSupport.select(tonic, Tonic.C);
			for (final JComboBox<LabeledValue<Accidental>> accidental : accidentals.values()) {
				DialogSupport.select(accidental, Accidental.NATURAL);
			}
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(tonic, existing.getTonic());
			for (final char letter : LETTERS) {
				DialogSupport.select(accidentals.get(letter), existing.get(letter));
			}
			visibility.load(existing);
		}

		addTab("Key Signature", form);
		addTab("Visibility", visibility);
	}

	private static JComboBox<LabeledValue<Accidental>> createAccidentalCombo() {
		return DialogSupport.choiceCombo(new LabeledValue<>(Accidental.FLAT, "Flat"),
				new LabeledValue<>(Accidental.NATURAL, "Natural"),
				new LabeledValue<>(Accidental.SHARP, "Sharp"));
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public KeySignature getElement() {
		final KeySignature result = new KeySignature();
		result.setTonic(DialogSupport.selected(tonic));
		for (final char letter : LETTERS) {
			result.set(letter, DialogSupport.selected(accidentals.get(letter)));
		}
		visibility.applyTo(result);
		if (existing != null) {
			DialogSupport.copyUneditedPlacement(existing, result);
		}
		return result;
	}

}
