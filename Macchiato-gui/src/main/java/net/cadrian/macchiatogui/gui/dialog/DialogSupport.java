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

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.function.Function;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JRootPane;
import javax.swing.JSpinner;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public final class DialogSupport {

	private static final String CANCEL_ACTION_KEY = "macchiato.dialog.cancel";

	private DialogSupport() {
		// utility class
	}

	public static void bindEscapeToCancel(final JDialog dialog, final Runnable cancelAction) {
		bindEscapeToCancel(dialog.getRootPane(), cancelAction);
	}

	public static JToolBar createButtonBar(final Component... buttons) {
		final JToolBar toolbar = new JToolBar();
		toolbar.setFloatable(false);
		toolbar.add(Box.createHorizontalGlue());
		for (final Component button : buttons) {
			toolbar.add(button);
		}
		return toolbar;
	}

	static void bindEscapeToCancel(final JRootPane rootPane, final Runnable cancelAction) {
		rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				CANCEL_ACTION_KEY);
		rootPane.getActionMap().put(CANCEL_ACTION_KEY, new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(final ActionEvent e) {
				cancelAction.run();
			}
		});
	}

	static <E extends Enum<E>> JComboBox<LabeledValue<E>> enumCombo(final E[] values,
			final Function<E, String> labeler) {
		final DefaultComboBoxModel<LabeledValue<E>> model = new DefaultComboBoxModel<>();
		for (final E value : values) {
			model.addElement(new LabeledValue<>(value, labeler.apply(value)));
		}
		return new JComboBox<>(model);
	}

	@SafeVarargs
	static <T> JComboBox<LabeledValue<T>> choiceCombo(final LabeledValue<T>... choices) {
		final DefaultComboBoxModel<LabeledValue<T>> model = new DefaultComboBoxModel<>();
		for (final LabeledValue<T> choice : choices) {
			model.addElement(choice);
		}
		return new JComboBox<>(model);
	}

	static <T> void select(final JComboBox<LabeledValue<T>> combo, final T value) {
		for (int i = 0; i < combo.getItemCount(); i++) {
			if (Objects.equals(combo.getItemAt(i).value(), value)) {
				combo.setSelectedIndex(i);
				return;
			}
		}
		if (combo.getItemCount() > 0) {
			combo.setSelectedIndex(0);
		}
	}

	@SuppressWarnings("unchecked")
	static <T> T selected(final JComboBox<LabeledValue<T>> combo) {
		final LabeledValue<T> item = (LabeledValue<T>) combo.getSelectedItem();
		return item == null ? null : item.value();
	}

	static String humanize(final Enum<?> value) {
		final String[] words = value.name().toLowerCase().split("_");
		final StringBuilder result = new StringBuilder();
		for (final String word : words) {
			if (result.length() > 0) {
				result.append(' ');
			}
			result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return result.toString();
	}

	static String directionLabel(final Enum<?> direction) {
		return "AUTO".equals(direction.name()) ? "Default" : humanize(direction);
	}

	static JSpinner doubleSpinner(final double value, final double min, final double max, final double step) {
		final JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, step));
		spinner.setEditor(new JSpinner.NumberEditor(spinner, "0.00"));
		return spinner;
	}

	static JSpinner intSpinner(final int value, final int min, final int max, final int step) {
		return new JSpinner(new SpinnerNumberModel(value, min, max, step));
	}

	static void copyUneditedPlacement(final VisibleElement source, final VisibleElement target) {
		target.setWide(source.isWide());
		for (int i = 0; i < source.getPositionCount(); i++) {
			target.setPosition(i, source.getPosition(i));
		}
	}

}
