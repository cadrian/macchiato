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

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class SustainPedalDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JRadioButton down = new JRadioButton("Down", true);
	private final JRadioButton released = new JRadioButton("Released");
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();

	public SustainPedalDialog(final Window parent) {
		this(parent, null, 0f);
	}

	public SustainPedalDialog(final Window parent, final float initialPosition) {
		this(parent, null, initialPosition);
	}

	public SustainPedalDialog(final Window parent, final SustainPedal existing) {
		this(parent, existing, existing == null ? 0f : existing.getPosition(0));
	}

	private SustainPedalDialog(final Window parent, final SustainPedal existing, final float initialPosition) {
		super(parent, "Sustain Pedal");

		final JPanel stylePanel = createStylePanel();
		if (existing == null) {
			down.setSelected(true);
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			if (existing.getStatus() == SustainPedal.Status.Released) {
				released.setSelected(true);
			} else {
				down.setSelected(true);
			}
			placement.load(existing);
			visibility.load(existing);
		}

		addTab("Sustain Pedal", stylePanel);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	private JPanel createStylePanel() {
		final JPanel panel = new JPanel(new BorderLayout());
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		final JPanel style = new JPanel(new GridLayout(1, 2, 8, 4));
		style.setBorder(BorderFactory.createTitledBorder("Style"));
		final ButtonGroup group = new ButtonGroup();
		group.add(down);
		group.add(released);
		style.add(down);
		style.add(released);

		panel.add(style, BorderLayout.NORTH);
		return panel;
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public SustainPedal getElement() {
		return getPedal();
	}

	public SustainPedal getPedal() {
		final SustainPedal result = new SustainPedal();
		result.setStatus(getStatus());
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

	public SustainPedal.Status getStatus() {
		return released.isSelected() ? SustainPedal.Status.Released : SustainPedal.Status.Down;
	}

}
