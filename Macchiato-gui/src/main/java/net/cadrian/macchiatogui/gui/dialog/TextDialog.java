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
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TextDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final JTextArea expression = new JTextArea(4, 32);
	private final JComboBox<LabeledValue<String>> displayFont;
	private final JSpinner scale = DialogSupport.intSpinner(100, 10, 500, 5);
	private final JComboBox<LabeledValue<TextJustify>> justify;
	private final JComboBox<LabeledValue<TextPlacement>> placement;
	private final PlacementPanel placementPanel = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Text existing;

	@SuppressWarnings("unchecked")
	public TextDialog(final Window parent, final Text existing) {
		this(parent, existing, 0f);
	}

	@SuppressWarnings("unchecked")
	public TextDialog(final Window parent, final Text existing, final float initialPosition) {
		super(parent, "Text Expression");
		this.existing = existing;

		final LabeledValue<String>[] fontChoices = new LabeledValue[FontStyle.values().length];
		for (int i = 0; i < fontChoices.length; i++) {
			final FontStyle style = FontStyle.values()[i];
			fontChoices[i] = new LabeledValue<>(style.getKey(), style.getLabel());
		}
		displayFont = DialogSupport.choiceCombo(fontChoices);
		justify = DialogSupport.enumCombo(TextJustify.values(), TextJustify::toString);
		placement = DialogSupport.enumCombo(TextPlacement.values(), TextPlacement::toString);

		if (existing == null) {
			expression.setText("");
			DialogSupport.select(displayFont, FontStyle.STAFF_ITALIC.getKey());
			DialogSupport.select(justify, TextJustify.LEFT);
			DialogSupport.select(placement, TextPlacement.BEST_FIT_FORWARD);
			placementPanel.load(initialPosition, false);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			expression.setText(existing.getText());
			DialogSupport.select(displayFont, existing.getFont());
			scale.setValue(Math.round(existing.getScale()));
			DialogSupport.select(justify, existing.getJustify());
			DialogSupport.select(placement, existing.getPlacement());
			placementPanel.load(existing);
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		final JScrollPane expressionScroll = new JScrollPane(expression);
		expressionScroll.setPreferredSize(new Dimension(360, 90));
		form.addRow("Expression", expressionScroll);
		form.addRow("Display Font", displayFont);
		form.addRow("Scaling (%)", scale);
		form.addRow("Justify", justify);
		form.addRow("Placement", placement);
		final JButton charMap = new JButton("Char Map…");
		charMap.addActionListener(e -> showCharMap());
		form.addWide(charMap);
		addTab("Text", form);
		addTab("Placement", placementPanel);
		addTab("Visibility", visibility);
	}

	private void showCharMap() {
		final JDialog dialog = new JDialog(this, "Character Map", ModalityType.APPLICATION_MODAL);
		final JPanel grid = new JPanel(new GridLayout(16, 16, 1, 1));
		for (int code = 32; code < 256; code++) {
			final String value = Character.toString((char) code);
			final JButton button = new JButton(value);
			button.setMargin(new java.awt.Insets(0, 0, 0, 0));
			button.setToolTipText(String.format("U+%04X", code));
			button.addActionListener(e -> {
				expression.append(value);
				expression.requestFocusInWindow();
				dialog.dispose();
			});
			grid.add(button);
		}
		dialog.setContentPane(new JScrollPane(grid));
		dialog.pack();
		dialog.setLocationRelativeTo(this);
		dialog.setVisible(true);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Text getElement() {
		final Text result = new Text();
		result.setText(expression.getText());
		result.setFont(DialogSupport.selected(displayFont));
		result.setScale(((Number) scale.getValue()).floatValue());
		result.setJustify(DialogSupport.selected(justify));
		result.setPlacement(DialogSupport.selected(placement));
		placementPanel.applyTo(result);
		visibility.applyTo(result);
		if (existing != null) {
			for (int i = 0; i < existing.getPositionCount(); i++) {
				result.setPosition(i, existing.getPosition(i));
			}
		}
		return result;
	}

}
