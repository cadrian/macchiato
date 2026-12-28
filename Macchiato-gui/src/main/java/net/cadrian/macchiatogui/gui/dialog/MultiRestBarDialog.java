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

import javax.swing.JCheckBox;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class MultiRestBarDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JSpinner barCount = DialogSupport.intSpinner(4, 1, 1000, 1);
	private final JCheckBox printOnce = new JCheckBox("Show only once");
	private final JCheckBox showBars = new JCheckBox("Print bar lines");
	private final JCheckBox showRests = new JCheckBox("Print whole rests");
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final MultiRestBar existing;

	public MultiRestBarDialog(final Window parent, final MultiRestBar existing) {
		super(parent, "Multi-measure Rest");
		this.existing = existing;

		if (existing == null) {
			visibility.load(Visibility.DEFAULT, null);
		} else {
			barCount.setValue(existing.getBarCount());
			printOnce.setSelected(existing.isPrintOnce());
			showBars.setSelected(existing.isShowBars());
			showRests.setSelected(existing.isShowRests());
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Number of bars", barCount);
		form.addWide(printOnce);
		form.addWide(showBars);
		form.addWide(showRests);
		addTab("Multi-measure Rest", form);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public MultiRestBar getElement() {
		final MultiRestBar result = new MultiRestBar();
		result.setBarCount(((Number) barCount.getValue()).intValue());
		result.setPrintOnce(printOnce.isSelected());
		result.setShowBars(showBars.isSelected());
		result.setShowRests(showRests.isSelected());
		if (existing != null) {
			result.setStyle(existing.getStyle());
			result.setSysBreak(existing.isSysBreak());
			result.setExcludeFromBarCount(existing.isExcludeFromBarCount());
			DialogSupport.copyUneditedPlacement(existing, result);
		}
		visibility.applyTo(result);
		return result;
	}

}
