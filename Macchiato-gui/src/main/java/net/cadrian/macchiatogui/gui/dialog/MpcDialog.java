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

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcPoint;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class MpcDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;
	private static final int MAX_SETTINGS = 4;

	private final JComboBox<LabeledValue<MpcController>> controller;
	private final JComboBox<LabeledValue<MpcStyle>> style;
	private final JComboBox<LabeledValue<NoteDuration>> timeResolution;
	private final JSpinner sweepResolution = DialogSupport.intSpinner(1, 1, 1000, 1);
	private final JCheckBox[] enabled = new JCheckBox[MAX_SETTINGS];
	private final JSpinner[] offsets = new JSpinner[MAX_SETTINGS];
	private final JSlider[] sliders = new JSlider[MAX_SETTINGS];
	private final JSpinner[] values = new JSpinner[MAX_SETTINGS];
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();

	public MpcDialog(final Window parent, final Mpc existing) {
		this(parent, existing, 0f);
	}

	public MpcDialog(final Window parent, final Mpc existing, final float initialPosition) {
		super(parent, "Multi-Point Controller");
		controller = DialogSupport.enumCombo(MpcController.values(), MpcController::getLabel);
		style = DialogSupport.enumCombo(MpcStyle.values(), MpcStyle::getLabel);
		timeResolution = DialogSupport.enumCombo(NoteDuration.values(), MpcDialog::timeResolutionLabel);

		for (int i = 0; i < MAX_SETTINGS; i++) {
			offsets[i] = DialogSupport.intSpinner(0, 0, 100000, 1);
			sliders[i] = new JSlider(0, 127, 64);
			sliders[i].setMajorTickSpacing(64);
			sliders[i].setPaintTicks(true);
			sliders[i].setPaintLabels(true);
			values[i] = DialogSupport.intSpinner(64, 0, 127, 1);
			final int index = i;
			sliders[i].addChangeListener(e -> values[index].setValue(sliders[index].getValue()));
			values[i].addChangeListener(e -> {
				final int value = ((Number) values[index].getValue()).intValue();
				if (sliders[index].getValue() != value) {
					sliders[index].setValue(value);
				}
			});
			if (i > 0) {
				enabled[i] = new JCheckBox("Setting " + (i + 1));
				enabled[i].addActionListener(e -> updateRowEnabled(index));
			}
		}

		final JPanel mpcPanel = new JPanel(new GridBagLayout());
		mpcPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(4, 4, 4, 8);
		gbc.anchor = GridBagConstraints.WEST;

		gbc.gridx = 0;
		gbc.gridy = 0;
		mpcPanel.add(new JLabel("Controller"), gbc);
		gbc.gridx = 1;
		gbc.gridwidth = 2;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		mpcPanel.add(controller, gbc);
		gbc.gridx = 3;
		gbc.gridwidth = 1;
		gbc.fill = GridBagConstraints.NONE;
		gbc.weightx = 0.0;
		mpcPanel.add(new JLabel("Style"), gbc);
		gbc.gridx = 4;
		gbc.gridwidth = 2;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		mpcPanel.add(style, gbc);

		gbc.gridy++;
		gbc.gridx = 0;
		gbc.gridwidth = 1;
		gbc.fill = GridBagConstraints.NONE;
		gbc.weightx = 0.0;
		mpcPanel.add(new JLabel("Time"), gbc);
		gbc.gridx = 1;
		gbc.gridwidth = 2;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		mpcPanel.add(timeResolution, gbc);
		gbc.gridx = 3;
		gbc.gridwidth = 1;
		gbc.fill = GridBagConstraints.NONE;
		gbc.weightx = 0.0;
		mpcPanel.add(new JLabel("Sweep Resolution"), gbc);
		gbc.gridx = 4;
		gbc.gridwidth = 2;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		mpcPanel.add(sweepResolution, gbc);

		gbc.gridy++;
		gbc.gridx = 0;
		gbc.gridwidth = 1;
		gbc.fill = GridBagConstraints.NONE;
		gbc.weightx = 0.0;
		mpcPanel.add(new JLabel("Setting"), gbc);
		gbc.gridx = 1;
		mpcPanel.add(new JLabel("Time Offset"), gbc);
		gbc.gridx = 2;
		gbc.gridwidth = 3;
		mpcPanel.add(new JLabel("Controller Value"), gbc);

		for (int i = 0; i < MAX_SETTINGS; i++) {
			gbc.gridy++;
			gbc.gridx = 0;
			gbc.gridwidth = 1;
			gbc.fill = GridBagConstraints.NONE;
			gbc.weightx = 0.0;
			if (enabled[i] == null) {
				mpcPanel.add(new JLabel("Initial"), gbc);
			} else {
				mpcPanel.add(enabled[i], gbc);
			}
			gbc.gridx = 1;
			mpcPanel.add(offsets[i], gbc);
			gbc.gridx = 2;
			gbc.fill = GridBagConstraints.HORIZONTAL;
			gbc.weightx = 1.0;
			mpcPanel.add(sliders[i], gbc);
			gbc.gridx = 5;
			gbc.fill = GridBagConstraints.NONE;
			gbc.weightx = 0.0;
			mpcPanel.add(values[i], gbc);
		}

		if (existing == null) {
			DialogSupport.select(controller, MpcController.TEMPO);
			DialogSupport.select(style, MpcStyle.LINEAR_SWEEP);
			DialogSupport.select(timeResolution, NoteDuration.EIGHTH);
			sweepResolution.setValue(1);
			for (int i = 0; i < MAX_SETTINGS; i++) {
				offsets[i].setValue(0);
				values[i].setValue(64);
				sliders[i].setValue(64);
				if (enabled[i] != null) {
					enabled[i].setSelected(i == 0);
				}
			}
			placement.load(initialPosition, true);
			visibility.load(Visibility.NEVER, null);
		} else {
			DialogSupport.select(controller, existing.getController());
			DialogSupport.select(style, existing.getStyle());
			DialogSupport.select(timeResolution, existing.getTimeResolution());
			sweepResolution.setValue(existing.getSweepResolution());
			final List<MpcPoint> points = existing.getPoints();
			for (int i = 0; i < MAX_SETTINGS; i++) {
				final boolean present = i < points.size();
				final int offset = present && points.get(i).getTimeOffset() != null ? points.get(i).getTimeOffset() : 0;
				final int value = present ? points.get(i).getValue() : 64;
				offsets[i].setValue(offset);
				values[i].setValue(value);
				sliders[i].setValue(value);
				if (enabled[i] != null) {
					enabled[i].setSelected(present);
				}
			}
			placement.load(existing);
			visibility.load(existing);
		}
		for (int i = 1; i < MAX_SETTINGS; i++) {
			updateRowEnabled(i);
		}

		addTab("MPC", mpcPanel);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	private static String timeResolutionLabel(final NoteDuration duration) {
		return switch (duration) {
		case WHOLE -> "Whole";
		case HALF -> "Half";
		case QUARTER -> "Quarter";
		case EIGHTH -> "Eighth";
		case SIXTEENTH -> "Sixteenth";
		case THIRTY_SECOND -> "Thirtysecond";
		case SIXTY_FOURTH -> "Sixtyfourth";
		default -> duration.name();
		};
	}

	private void updateRowEnabled(final int index) {
		final boolean on = enabled[index] != null && enabled[index].isSelected();
		offsets[index].setEnabled(on);
		sliders[index].setEnabled(on);
		values[index].setEnabled(on);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Mpc getElement() {
		final Mpc result = new Mpc();
		result.setController(DialogSupport.selected(controller));
		result.setStyle(DialogSupport.selected(style));
		result.setTimeResolution(DialogSupport.selected(timeResolution));
		result.setSweepResolution(((Number) sweepResolution.getValue()).intValue());
		result.setPlacement(TextPlacement.AS_STAFF_SIGNATURE);
		result.clearPoints();
		result.addPoint(new MpcPoint(((Number) offsets[0].getValue()).intValue(),
				((Number) values[0].getValue()).intValue()));
		for (int i = 1; i < MAX_SETTINGS; i++) {
			if (enabled[i].isSelected()) {
				result.addPoint(new MpcPoint(((Number) offsets[i].getValue()).intValue(),
						((Number) values[i].getValue()).intValue()));
			}
		}
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
