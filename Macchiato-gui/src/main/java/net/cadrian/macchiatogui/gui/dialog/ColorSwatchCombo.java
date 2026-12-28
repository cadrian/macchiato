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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import javax.swing.UIManager;

import net.cadrian.macchiatogui.gui.main.ThemeColor;

class ColorSwatchCombo extends JComboBox<LabeledValue<String>> {

	private static final long serialVersionUID = 1L;

	ColorSwatchCombo() {
		super(createModel());
		setRenderer(new ColorOptionRenderer());
	}

	private static DefaultComboBoxModel<LabeledValue<String>> createModel() {
		final DefaultComboBoxModel<LabeledValue<String>> model = new DefaultComboBoxModel<>();
		model.addElement(new LabeledValue<>(null, "Default"));
		for (int i = 1; i <= 7; i++) {
			model.addElement(new LabeledValue<>(Integer.toString(i), "Highlight " + i));
		}
		return model;
	}

	void selectColor(final String colorValue) {
		final String normalized = normalizeColor(colorValue);
		for (int i = 0; i < getItemCount(); i++) {
			if (Objects.equals(getItemAt(i).value(), normalized)) {
				setSelectedIndex(i);
				return;
			}
		}
		setSelectedIndex(0);
	}

	private static String normalizeColor(final String colorValue) {
		if (colorValue == null || colorValue.isEmpty() || "Default".equals(colorValue)) {
			return null;
		}
		return colorValue.startsWith("Highlight ") ? colorValue.substring("Highlight ".length()) : colorValue;
	}

	@SuppressWarnings("unchecked")
	String getColor() {
		final LabeledValue<String> selected = (LabeledValue<String>) getSelectedItem();
		return selected == null ? null : selected.value();
	}

	private static Color optionColor(final String value) {
		if (value == null) {
			final Color foreground = UIManager.getColor("Label.foreground");
			return foreground == null ? Color.BLACK : foreground;
		}
		return ThemeColor.highlight(value).getColor();
	}

	private static class ColorOptionRenderer extends JPanel implements ListCellRenderer<LabeledValue<String>> {
		private static final long serialVersionUID = 1L;
		private static final int SWATCH_SIZE = 12;

		private final JPanel swatch = new JPanel();
		private final JLabel label = new JLabel();

		ColorOptionRenderer() {
			super(new BorderLayout(6, 0));
			setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
			swatch.setPreferredSize(new Dimension(SWATCH_SIZE, SWATCH_SIZE));
			swatch.setMinimumSize(new Dimension(SWATCH_SIZE, SWATCH_SIZE));
			swatch.setMaximumSize(new Dimension(SWATCH_SIZE, SWATCH_SIZE));
			swatch.setBorder(BorderFactory.createLineBorder(Color.GRAY));
			add(swatch, BorderLayout.WEST);
			add(label, BorderLayout.CENTER);
		}

		@Override
		public Component getListCellRendererComponent(final JList<? extends LabeledValue<String>> list,
				final LabeledValue<String> value, final int index, final boolean isSelected,
				final boolean cellHasFocus) {
			if (value != null) {
				label.setText(value.label());
				swatch.setBackground(optionColor(value.value()));
				swatch.setBorder(BorderFactory.createLineBorder(isSelected ? list.getSelectionForeground() : Color.GRAY));
				setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
				label.setForeground(isSelected ? list.getSelectionForeground() : list.getForeground());
			}
			return this;
		}

	}

}
