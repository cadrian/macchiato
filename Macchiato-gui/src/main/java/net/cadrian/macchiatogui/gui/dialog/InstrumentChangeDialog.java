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

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class InstrumentChangeDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final InstrumentPanel instrumentPanel;
	private final PlacementPanel placement = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final InstrumentChange existing;

	public InstrumentChangeDialog(final Window parent, final InstrumentChange existing,
			final ApplicationContext context) {
		this(parent, existing, context, 0f);
	}

	public InstrumentChangeDialog(final Window parent, final InstrumentChange existing, final ApplicationContext context,
			final float initialPosition) {
		super(parent, "Instrument Change");
		this.existing = existing;
		instrumentPanel = new InstrumentPanel(context);
		if (existing == null) {
			instrumentPanel.load(new StaffInstrument());
			placement.load(initialPosition, true);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			instrumentPanel.load(existing);
			placement.load(existing);
			visibility.load(existing);
		}
		addTab("Instrument", instrumentPanel);
		addTab("Placement", placement);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public InstrumentChange getElement() {
		final InstrumentChange result = new InstrumentChange();
		instrumentPanel.applyTo(result);
		placement.applyTo(result);
		visibility.applyTo(result);
		return result;
	}

}
