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
import java.util.EnumSet;

import javax.swing.JCheckBox;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class MarkerDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JCheckBox articulation = new JCheckBox("Articulation");
	private final JCheckBox slur = new JCheckBox("Slur");
	private final JCheckBox triplet = new JCheckBox("Triplet");
	private final JSpinner position = createPositionSpinner();
	private final VisibilityPanel visibility = new VisibilityPanel();

	public MarkerDialog(final Window parent, final Marker existing) {
		super(parent, "Marker");
		if (existing == null) {
			articulation.setSelected(true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			articulation.setSelected(existing.isTarget(MarkerTarget.ARTICULATION));
			slur.setSelected(existing.isTarget(MarkerTarget.SLUR));
			triplet.setSelected(existing.isTarget(MarkerTarget.TRIPLET));
			position.setValue((double) existing.getPosition());
			visibility.load(existing);
		}
		final FormPanel form = new FormPanel();
		form.addRow("Targets", articulation);
		form.addRow("", slur);
		form.addRow("", triplet);
		form.addRow("Position", position);
		addTab("Marker", form);
		addTab("Visibility", visibility);
	}

	private static JSpinner createPositionSpinner() {
		final JSpinner spinner = new JSpinner(new SpinnerNumberModel(0.0, -1000.0, 1000.0, 0.5));
		spinner.setEditor(new JSpinner.NumberEditor(spinner, "0.00"));
		return spinner;
	}

	@Override
	protected boolean apply() {
		if (!articulation.isSelected() && !slur.isSelected() && !triplet.isSelected()) {
			articulation.setSelected(true);
		}
		return true;
	}

	@Override
	public Marker getElement() {
		final Marker result = new Marker();
		final EnumSet<MarkerTarget> targets = EnumSet.noneOf(MarkerTarget.class);
		if (articulation.isSelected()) {
			targets.add(MarkerTarget.ARTICULATION);
		}
		if (slur.isSelected()) {
			targets.add(MarkerTarget.SLUR);
		}
		if (triplet.isSelected()) {
			targets.add(MarkerTarget.TRIPLET);
		}
		result.setTargets(targets);
		result.setPosition(((Number) position.getValue()).floatValue());
		visibility.applyTo(result);
		return result;
	}

}
