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
import javax.swing.JComboBox;

import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class BarDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JComboBox<LabeledValue<BarStyle>> style;
	private final JCheckBox sysBreak = new JCheckBox("Force system break (top staff only)");
	private final JCheckBox excludeFromBarCount = new JCheckBox("Exclude from bar count");
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Bar existing;

	public BarDialog(final Window parent, final Bar existing) {
		super(parent, "Bar Line");
		this.existing = existing;

		style = DialogSupport.enumCombo(BarStyle.values(), BarDialog::styleLabel);
		if (existing == null) {
			DialogSupport.select(style, BarStyle.SINGLE);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			DialogSupport.select(style, existing.getStyle());
			sysBreak.setSelected(existing.isSysBreak());
			excludeFromBarCount.setSelected(existing.isExcludeFromBarCount());
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Style", style);
		form.addWide(sysBreak);
		form.addWide(excludeFromBarCount);
		addTab("Bar Line", form);
		addTab("Visibility", visibility);
	}

	private static String styleLabel(final BarStyle style) {
		return switch (style) {
		case SINGLE -> "Standard";
		case DOUBLE -> "Double";
		case BROKEN_SINGLE -> "Broken Single";
		case BROKEN_DOUBLE -> "Broken Double";
		case SECTION_OPEN -> "Section Open";
		case SECTION_CLOSE -> "Section Close";
		case LOCAL_REPEAT_OPEN -> "Local Repeat Open";
		case LOCAL_REPEAT_CLOSE -> "Local Repeat Close";
		case MASTER_REPEAT_OPEN -> "Master Repeat Open";
		case MASTER_REPEAT_CLOSE -> "Master Repeat Close";
		case TRANSPARENT -> "Transparent";
		};
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Bar getElement() {
		final Bar result = new Bar();
		result.setStyle(DialogSupport.selected(style));
		result.setSysBreak(sysBreak.isSelected());
		result.setExcludeFromBarCount(excludeFromBarCount.isSelected());
		visibility.applyTo(result);
		if (existing != null) {
			DialogSupport.copyUneditedPlacement(existing, result);
		}
		return result;
	}

}
