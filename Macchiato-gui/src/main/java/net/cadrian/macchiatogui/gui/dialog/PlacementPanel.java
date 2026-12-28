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

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class PlacementPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	public enum Option {
		STAFF_POSITION, PRESERVE_WIDTH
	}

	private final JSpinner staffPosition;
	private final JCheckBox preserveWidth;

	public PlacementPanel(final Option... options) {
		setLayout(new GridBagLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		boolean showStaffPosition = false;
		boolean showPreserveWidth = false;
		for (final Option option : options) {
			switch (option) {
			case STAFF_POSITION:
				showStaffPosition = true;
				break;
			case PRESERVE_WIDTH:
				showPreserveWidth = true;
				break;
			default:
				throw new IllegalArgumentException("Unsupported placement option: " + option);
			}
		}

		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);

		if (showStaffPosition) {
			add(new JLabel("Staff Position"), gbc);

			final SpinnerNumberModel model = new SpinnerNumberModel(0.0, -1000.0, 1000.0, 0.5);
			staffPosition = new JSpinner(model);
			staffPosition.setEditor(new JSpinner.NumberEditor(staffPosition, "0.00"));
			staffPosition.setToolTipText(
					"Staff units (half the distance between staff lines). 0 is the staff center.");
			gbc.gridx = 1;
			gbc.fill = GridBagConstraints.HORIZONTAL;
			gbc.weightx = 1.0;
			add(staffPosition, gbc);

			gbc.gridx = 0;
			gbc.gridy++;
			gbc.fill = GridBagConstraints.NONE;
			gbc.weightx = 0.0;
		} else {
			staffPosition = null;
		}

		if (showPreserveWidth) {
			preserveWidth = new JCheckBox("Preserve Width");
			gbc.gridx = 0;
			gbc.gridwidth = 2;
			add(preserveWidth, gbc);
		} else {
			preserveWidth = null;
		}
	}

	public void load(final VisibleElement element) {
		load(element.getPositionCount() > 0 ? element.getPosition(0) : 0f, element.isWide());
	}

	public void load(final float position, final boolean wide) {
		if (staffPosition != null) {
			staffPosition.setValue(Double.valueOf(position));
		}
		if (preserveWidth != null) {
			preserveWidth.setSelected(wide);
		}
	}

	public void applyTo(final VisibleElement element) {
		if (staffPosition != null) {
			element.setPosition(0, getStaffPosition());
		}
		if (preserveWidth != null) {
			element.setWide(isPreserveWidth());
		}
	}

	public float getStaffPosition() {
		return staffPosition == null ? 0f : ((Number) staffPosition.getValue()).floatValue();
	}

	public boolean isPreserveWidth() {
		return preserveWidth != null && preserveWidth.isSelected();
	}

}
