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

import java.awt.FlowLayout;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.gui.print.PrintPreviewModel;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;

/**
 * Shared page-format/scale controls used by the print preview dialog.
 */
public class PrintPreviewSettingsPanel extends JPanel {

	private static final long serialVersionUID = 1L;
	private static final double MM_PER_INCH = 25.4;

	private final PrintPreviewModel model;
	private final Runnable onChange;
	private boolean updating;

	private final JComboBox<LabeledValue<PageFormatMode>> mode;
	private final JComboBox<String> paper;
	private final JSpinner widthMm;
	private final JSpinner heightMm;
	private final JComboBox<LabeledValue<PageOrientation>> orientation;
	private final JSpinner dpi;
	private final JSpinner printScale;
	private final JComboBox<String> printScalePreset;
	private static final String[] PRINT_SCALE_PRESETS = { "50", "75", "90", "100", "110", "125", "150", "Custom" };

	public PrintPreviewSettingsPanel(final PrintPreviewModel model, final Runnable onChange) {
		super(new FlowLayout(FlowLayout.LEFT, 6, 2));
		this.model = model;
		this.onChange = onChange != null ? onChange : () -> {
			// no-op
		};

		mode = DialogSupport.enumCombo(PageFormatMode.values(),
				v -> v == PageFormatMode.NWC_COMPAT ? "NWC-compatible" : "Explicit");
		paper = new JComboBox<>(new String[] { PaperFormat.A4_NAME, PaperFormat.LETTER_NAME, PaperFormat.CUSTOM_NAME });
		widthMm = DialogSupport.doubleSpinner(210.0, 1, 5000, 0.1);
		heightMm = DialogSupport.doubleSpinner(297.0, 1, 5000, 0.1);
		orientation = DialogSupport.enumCombo(PageOrientation.values(), DialogSupport::humanize);
		dpi = DialogSupport.intSpinner(PaperFormat.DEFAULT_DPI, 36, 4800, 1);
		printScale = DialogSupport.intSpinner(100, 10, 400, 5);
		printScalePreset = new JComboBox<>(PRINT_SCALE_PRESETS);

		add(new JLabel("Mode"));
		add(mode);
		add(new JLabel("Paper"));
		add(paper);
		add(new JLabel("W (mm)"));
		add(widthMm);
		add(new JLabel("H (mm)"));
		add(heightMm);
		add(new JLabel("Orientation"));
		add(orientation);
		add(new JLabel("DPI"));
		add(dpi);
		add(new JLabel("Scale %"));
		add(printScalePreset);
		add(printScale);

		mode.addActionListener(e -> changed());
		paper.addActionListener(e -> paperChanged());
		widthMm.addChangeListener(e -> changed());
		heightMm.addChangeListener(e -> changed());
		orientation.addActionListener(e -> changed());
		dpi.addChangeListener(e -> changed());
		printScale.addChangeListener(e -> {
			if (updating) {
				return;
			}
			updating = true;
			syncScalePreset();
			updating = false;
			changed();
		});
		printScalePreset.addActionListener(e -> {
			if (updating) {
				return;
			}
			final String selected = (String) printScalePreset.getSelectedItem();
			if (selected == null || "Custom".equals(selected)) {
				return;
			}
			updating = true;
			printScale.setValue(Integer.parseInt(selected));
			updating = false;
			changed();
		});
		load();
	}

	public void load() {
		updating = true;
		try {
			DialogSupport.select(mode, model.getPageFormatMode());
			final PaperFormat format = model.getPaperFormat();
			if (PaperFormat.A4_NAME.equals(format.getName())) {
				paper.setSelectedItem(PaperFormat.A4_NAME);
			} else if (PaperFormat.LETTER_NAME.equals(format.getName())) {
				paper.setSelectedItem(PaperFormat.LETTER_NAME);
			} else {
				paper.setSelectedItem(PaperFormat.CUSTOM_NAME);
			}
			widthMm.setValue(format.getPortraitWidthPoints() * MM_PER_INCH / 72.0);
			heightMm.setValue(format.getPortraitHeightPoints() * MM_PER_INCH / 72.0);
			DialogSupport.select(orientation, format.getOrientation());
			dpi.setValue(format.getPrintDpi());
			printScale.setValue((int) Math.round(model.getPrintScale() * 100.0));
			syncScalePreset();
			widthMm.setEnabled(PaperFormat.CUSTOM_NAME.equals(paper.getSelectedItem()));
			heightMm.setEnabled(PaperFormat.CUSTOM_NAME.equals(paper.getSelectedItem()));
		} finally {
			updating = false;
		}
	}

	private void syncScalePreset() {
		final String value = Integer.toString(((Number) printScale.getValue()).intValue());
		for (final String preset : PRINT_SCALE_PRESETS) {
			if (!"Custom".equals(preset) && preset.equals(value)) {
				printScalePreset.setSelectedItem(preset);
				return;
			}
		}
		printScalePreset.setSelectedItem("Custom");
	}

	private void paperChanged() {
		if (updating) {
			return;
		}
		final String selected = (String) paper.getSelectedItem();
		updating = true;
		try {
			if (PaperFormat.A4_NAME.equals(selected)) {
				widthMm.setValue(PaperFormat.A4_WIDTH_POINTS * MM_PER_INCH / 72.0);
				heightMm.setValue(PaperFormat.A4_HEIGHT_POINTS * MM_PER_INCH / 72.0);
			} else if (PaperFormat.LETTER_NAME.equals(selected)) {
				widthMm.setValue(PaperFormat.LETTER_WIDTH_POINTS * MM_PER_INCH / 72.0);
				heightMm.setValue(PaperFormat.LETTER_HEIGHT_POINTS * MM_PER_INCH / 72.0);
			}
		} finally {
			updating = false;
		}
		final boolean custom = PaperFormat.CUSTOM_NAME.equals(selected);
		widthMm.setEnabled(custom);
		heightMm.setEnabled(custom);
		changed();
	}

	private void changed() {
		if (updating) {
			return;
		}
		updating = true;
		try {
			final PageFormatMode selectedMode = DialogSupport.selected(mode);
			if (selectedMode != null) {
				model.setPageFormatMode(selectedMode);
			}
			final String selectedPaper = (String) paper.getSelectedItem();
			final PageOrientation selectedOrientation = DialogSupport.selected(orientation);
			final int selectedDpi = ((Number) dpi.getValue()).intValue();
			final PaperFormat format;
			if (PaperFormat.A4_NAME.equals(selectedPaper)) {
				format = PaperFormat.a4(selectedOrientation, selectedDpi);
			} else if (PaperFormat.LETTER_NAME.equals(selectedPaper)) {
				format = PaperFormat.letter(selectedOrientation, selectedDpi);
			} else {
				final double widthPoints = ((Number) widthMm.getValue()).doubleValue() * 72.0 / MM_PER_INCH;
				final double heightPoints = ((Number) heightMm.getValue()).doubleValue() * 72.0 / MM_PER_INCH;
				format = PaperFormat.custom(PaperFormat.CUSTOM_NAME, widthPoints, heightPoints, selectedOrientation,
						selectedDpi);
			}
			model.setPaperFormat(format);
			model.setPrintScale(((Number) printScale.getValue()).doubleValue() / 100.0);
		} finally {
			updating = false;
		}
		onChange.run();
	}

}
