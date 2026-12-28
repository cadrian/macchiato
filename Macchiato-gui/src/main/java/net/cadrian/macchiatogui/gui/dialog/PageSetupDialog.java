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
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.text.DecimalFormat;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.Font;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.MarginUnits;
import net.cadrian.macchiatogui.nwc.model.Margins;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;

public class PageSetupDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final Score score;
	private final PageSetup working;
	private final boolean[] staffVisible;
	private final List<JCheckBox> staffChecks = new ArrayList<>();
	private final List<Integer> staffCheckIndices = new ArrayList<>();
	private final List<JCheckBox> groupChecks = new ArrayList<>();
	private final List<String> groupNames = new ArrayList<>();
	private final JCheckBox allowLayering = new JCheckBox("Allow Layering");

	private final JComboBox<String> notationTypeface = new JComboBox<>(ScoreFonts.availableSmufflFamilies());
	private final JSpinner staffSize;
	private final JCheckBox proportionallyScaleStaffFonts = new JCheckBox("Proportionately Scale Other Staff Font Sizes");
	private final FontTableModel fontTableModel;
	private final JTable fontTable;
	private double lastStaffSize;
	private final JCheckBox titlePage = new JCheckBox("Title Page Info");
	private final JCheckBox justifyVertically = new JCheckBox("Justify printed systems vertically");
	private final JCheckBox extendLastSystem = new JCheckBox("Extend last system");
	private final JCheckBox durationPadding = new JCheckBox("Increase note spacing for larger note durations");
	private final JCheckBox printSystemSeparator = new JCheckBox("Print multi-staff system separator marks");
	private final JCheckBox pageNumbering = new JCheckBox("Page Numbering");
	private final JSpinner pageNumbersFrom = DialogSupport.intSpinner(1, 1, 100000, 1);
	private final JComboBox<LabeledValue<StaffLabels>> staffLabels;
	private final JComboBox<LabeledValue<BarNumbers>> barNumbers;
	private final JSpinner startingBar = DialogSupport.intSpinner(1, 0, 100000, 1);
	private final JSpinner marginTop;
	private final JSpinner marginBottom;
	private final JSpinner marginInside;
	private final JSpinner marginOutside;
	private final JCheckBox mirrorMargins = new JCheckBox("Mirror Margins");
	private final JComboBox<LabeledValue<MarginUnits>> marginUnits;
	private MarginUnits currentUnits;

	private boolean ok;

	public PageSetupDialog(final Window parent, final Score score) {
		super(parent, "Page Setup", ModalityType.APPLICATION_MODAL);
		this.score = score;
		working = score.getProperties().getPageSetup().copy();
		staffVisible = new boolean[score.getStaffCount()];
		for (int i = 0; i < score.getStaffCount(); i++) {
			staffVisible[i] = score.getStaff(i).getProperties().isVisible();
		}

		final PageSetup ps = working;
		staffSize = DialogSupport.doubleSpinner(ps.getStaffSize() > 0 ? ps.getStaffSize() : 26.25, 1, 500, 0.5);
		lastStaffSize = ((Number) staffSize.getValue()).doubleValue();
		proportionallyScaleStaffFonts.setSelected(ps.isProportionallyScaleStaffFonts());
		notationTypeface.setEditable(false);
		notationTypeface.setSelectedItem(ps.getNotationTypeface());
		if (!ps.getNotationTypeface().equals(notationTypeface.getSelectedItem())) {
			notationTypeface.setSelectedItem(PageSetup.DEFAULT_NOTATION_TYPEFACE);
		}

		titlePage.setSelected(ps.isTitlePage());
		justifyVertically.setSelected(ps.isJustifyVertically());
		extendLastSystem.setSelected(ps.isExtendLastSystem());
		durationPadding.setSelected(ps.isDurationPadding());
		printSystemSeparator.setSelected(ps.isPrintSystemSeparatorMark());
		pageNumbering.setSelected(ps.getPageNumbers() != 0);
		pageNumbersFrom.setValue(ps.getPageNumbers() > 0 ? ps.getPageNumbers() : 1);
		pageNumbering.addActionListener(e -> pageNumbersFrom.setEnabled(pageNumbering.isSelected()));
		pageNumbersFrom.setEnabled(pageNumbering.isSelected());
		staffLabels = DialogSupport.enumCombo(StaffLabels.values(), v -> v.name().equals("NONE") ? "None"
				: DialogSupport.humanize(v));
		DialogSupport.select(staffLabels, ps.getStaffLabels());
		barNumbers = DialogSupport.enumCombo(BarNumbers.values(), v -> DialogSupport.humanize(v));
		DialogSupport.select(barNumbers, ps.getBarNumbers());
		startingBar.setValue(Math.max(0, ps.getStartingBar()));

		marginUnits = DialogSupport.enumCombo(MarginUnits.values(), MarginUnits::toString);
		DialogSupport.select(marginUnits, ps.getMarginUnits());
		currentUnits = ps.getMarginUnits();
		marginTop = DialogSupport.doubleSpinner(currentUnits.toDisplay(ps.getMargins().getTop()), 0, 1000, 0.1);
		marginBottom = DialogSupport.doubleSpinner(currentUnits.toDisplay(ps.getMargins().getBottom()), 0, 1000, 0.1);
		marginInside = DialogSupport.doubleSpinner(currentUnits.toDisplay(ps.getMargins().getLeft()), 0, 1000, 0.1);
		marginOutside = DialogSupport.doubleSpinner(currentUnits.toDisplay(ps.getMargins().getRight()), 0, 1000, 0.1);
		mirrorMargins.setSelected(ps.getMargins().isMirror());
		marginUnits.addActionListener(e -> marginUnitsChanged());

		fontTableModel = new FontTableModel();
		fontTable = new JTable(fontTableModel);
		fontTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		fontTable.setRowSelectionAllowed(true);
		fontTable.setColumnSelectionAllowed(false);
		fontTable.setFillsViewportHeight(true);
		fontTable.getSelectionModel().setSelectionInterval(0, 0);
		fontTable.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(final java.awt.event.MouseEvent e) {
				if (e.getClickCount() == 2) {
					final int row = fontTable.rowAtPoint(e.getPoint());
					if (row >= 0) {
						modifyFont(FontStyle.values()[fontTable.convertRowIndexToModel(row)]);
					}
				}
			}
		});
		staffSize.addChangeListener(e -> {
			final double newSize = ((Number) staffSize.getValue()).doubleValue();
			if (Math.abs(newSize - lastStaffSize) > 0.0001) {
				if (proportionallyScaleStaffFonts.isSelected() && lastStaffSize > 0) {
					scaleStaffFonts((float) (newSize / lastStaffSize));
				}
				lastStaffSize = newSize;
			}
		});

		final JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Contents", createContentsTab());
		tabs.addTab("Fonts", createFontsTab());
		tabs.addTab("Options", createOptionsTab());
		tabs.addTab("Margins", createMarginsTab());

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			if (apply()) {
				ok = true;
				dispose();
			}
		});
		final JButton cancelButton = new JButton("Cancel");
		cancelButton.addActionListener(e -> cancel());
		DialogSupport.bindEscapeToCancel(this, this::cancel);

		setLayout(new BorderLayout(0, 8));
		add(tabs, BorderLayout.CENTER);
		add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);
	}

	private JPanel createContentsTab() {
		final JPanel panel = new JPanel(new BorderLayout(8, 8));
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		allowLayering.setSelected(working.isAllowLayering());
		panel.add(allowLayering, BorderLayout.NORTH);

		final Map<String, List<Integer>> groups = new LinkedHashMap<>();
		for (int i = 0; i < score.getStaffCount(); i++) {
			final Staff staff = score.getStaff(i);
			final String group = staff.getGroup() == null || staff.getGroup().isBlank() ? "Ungrouped"
					: staff.getGroup();
			groups.computeIfAbsent(group, k -> new ArrayList<>()).add(i);
		}
		final JPanel listPanel = new JPanel();
		listPanel.setLayout(new javax.swing.BoxLayout(listPanel, javax.swing.BoxLayout.Y_AXIS));
		for (final Map.Entry<String, List<Integer>> entry : groups.entrySet()) {
			final JCheckBox groupCheck = new JCheckBox(entry.getKey());
			groupCheck.setFont(groupCheck.getFont().deriveFont(java.awt.Font.BOLD));
			groupChecks.add(groupCheck);
			groupNames.add(entry.getKey());
			final List<JCheckBox> children = new ArrayList<>();
			for (final Integer index : entry.getValue()) {
				final Staff staff = score.getStaff(index);
				final String name = staff.getName() == null || staff.getName().isBlank() ? "Staff " + (index + 1)
						: staff.getName();
				final JCheckBox check = new JCheckBox(name);
				check.setSelected(staffVisible[index]);
				check.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 0));
				staffChecks.add(check);
				staffCheckIndices.add(index);
				children.add(check);
				check.addActionListener(e -> syncGroupCheck(entry.getKey()));
				listPanel.add(check);
			}
			groupCheck.setSelected(children.stream().allMatch(JCheckBox::isSelected));
			groupCheck.addActionListener(e -> {
				for (final JCheckBox child : children) {
					child.setSelected(groupCheck.isSelected());
				}
			});
			listPanel.add(groupCheck, 0);
		}
		panel.add(new JScrollPane(listPanel), BorderLayout.CENTER);
		return panel;
	}

	private void syncGroupCheck(final String groupName) {
		final int groupIndex = groupNames.indexOf(groupName);
		if (groupIndex < 0) {
			return;
		}
		boolean all = true;
		for (int i = 0; i < score.getStaffCount(); i++) {
			final String group = score.getStaff(i).getGroup() == null || score.getStaff(i).getGroup().isBlank()
					? "Ungrouped"
					: score.getStaff(i).getGroup();
			if (groupName.equals(group) && !staffVisible[i]) {
				all = false;
			}
		}
		// update from current checkbox states instead of stale array
		all = true;
		int cursor = 0;
		for (int g = 0; g < groupNames.size(); g++) {
			final int count = groupSize(groupNames.get(g));
			if (g == groupIndex) {
				for (int k = 0; k < count; k++) {
					if (!staffChecks.get(cursor + k).isSelected()) {
						all = false;
					}
				}
			}
			cursor += count;
		}
		groupChecks.get(groupIndex).setSelected(all);
	}

	private int groupSize(final String groupName) {
		int count = 0;
		for (int i = 0; i < score.getStaffCount(); i++) {
			final String group = score.getStaff(i).getGroup() == null || score.getStaff(i).getGroup().isBlank()
					? "Ungrouped"
					: score.getStaff(i).getGroup();
			if (groupName.equals(group)) {
				count++;
			}
		}
		return count;
	}

	private JPanel createFontsTab() {
		final JPanel panel = new JPanel(new BorderLayout(8, 8));
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		panel.add(createStaffMetricsPanel(), BorderLayout.NORTH);

		final JScrollPane scroll = new JScrollPane(fontTable);
		scroll.setPreferredSize(new Dimension(520, 220));
		panel.add(scroll, BorderLayout.CENTER);

		final JButton modify = new JButton("Modify…");
		modify.addActionListener(e -> {
			final int row = fontTable.getSelectedRow();
			if (row >= 0) {
				modifyFont(FontStyle.values()[fontTable.convertRowIndexToModel(row)]);
			}
		});
		final JPanel bottom = new JPanel(new BorderLayout());
		bottom.add(modify, BorderLayout.CENTER);
		panel.add(bottom, BorderLayout.SOUTH);
		return panel;
	}

	private JPanel createStaffMetricsPanel() {
		final JPanel panel = new JPanel(new BorderLayout());
		panel.setBorder(BorderFactory.createTitledBorder("Staff Metrics"));
		final FormPanel form = new FormPanel();
		form.addRow("Staff Size (pt)", staffSize);
		form.addWide(proportionallyScaleStaffFonts);
		form.addRow("Notation Typeface", notationTypeface);
		panel.add(form, BorderLayout.CENTER);
		return panel;
	}

	private void scaleStaffFonts(final float ratio) {
		for (final FontStyle style : FontStyle.values()) {
			if (style.name().startsWith("STAFF") || style.name().startsWith("USER")) {
				final Font font = working.getFonts().getFont(style);
				font.setSize(Math.max(1f, font.getSize() * ratio));
			}
		}
		fontTableModel.fireTableDataChanged();
	}

	private JPanel createOptionsTab() {
		final FormPanel form = new FormPanel();
		form.addWide(titlePage);
		form.addWide(justifyVertically);
		form.addWide(extendLastSystem);
		form.addWide(durationPadding);
		form.addWide(printSystemSeparator);
		form.addWide(pageNumbering);
		form.addRow("From", pageNumbersFrom);
		form.addRow("Staff Labels", staffLabels);
		form.addRow("Measure Numbers", barNumbers);
		form.addRow("Measure Start", startingBar);
		return form;
	}

	private JPanel createMarginsTab() {
		final FormPanel form = new FormPanel();
		form.addRow("Top of Page", marginTop);
		form.addRow("Inside Edge", marginInside);
		form.addRow("Outside Edge", marginOutside);
		form.addRow("Bottom of Page", marginBottom);
		form.addWide(mirrorMargins);
		form.addRow("Measure Units", marginUnits);
		return form;
	}

	private void marginUnitsChanged() {
		final MarginUnits selected = DialogSupport.selected(marginUnits);
		if (selected == null || selected == currentUnits) {
			return;
		}
		convertSpinner(marginTop, currentUnits, selected);
		convertSpinner(marginBottom, currentUnits, selected);
		convertSpinner(marginInside, currentUnits, selected);
		convertSpinner(marginOutside, currentUnits, selected);
		currentUnits = selected;
	}

	private static void convertSpinner(final JSpinner spinner, final MarginUnits from, final MarginUnits to) {
		final float display = ((Number) spinner.getValue()).floatValue();
		final float cm = from.fromDisplay(display);
		spinner.setValue(Double.valueOf(to.toDisplay(cm)));
	}

	private void modifyFont(final FontStyle style) {
		final Font font = working.getFonts().getFont(style);
		final FontEditDialog dialog = new FontEditDialog(this, working, style, font);
		if (dialog.showDialog()) {
			font.setTypeface(dialog.getTypeface());
			font.setSize(dialog.getFontSize());
			font.setBold(dialog.isBold());
			font.setItalic(dialog.isItalic());
			fontTableModel.fireTableDataChanged();
		}
	}

	private boolean apply() {
		working.setNotationTypeface((String) notationTypeface.getSelectedItem());
		working.setProportionallyScaleStaffFonts(proportionallyScaleStaffFonts.isSelected());
		working.setStaffSize(((Number) staffSize.getValue()).floatValue());
		working.setTitlePage(titlePage.isSelected());
		working.setJustifyVertically(justifyVertically.isSelected());
		working.setExtendLastSystem(extendLastSystem.isSelected());
		working.setDurationPadding(durationPadding.isSelected());
		working.setPrintSystemSeparatorMark(printSystemSeparator.isSelected());
		working.setPageNumbers(pageNumbering.isSelected() ? ((Number) pageNumbersFrom.getValue()).intValue() : 0);
		working.setStaffLabels(DialogSupport.selected(staffLabels));
		working.setBarNumbers(DialogSupport.selected(barNumbers));
		working.setStartingBar(((Number) startingBar.getValue()).intValue());
		final MarginUnits units = DialogSupport.selected(marginUnits);
		working.setMarginUnits(units);
		final Margins margins = working.getMargins();
		margins.setTop(units.fromDisplay(((Number) marginTop.getValue()).floatValue()));
		margins.setBottom(units.fromDisplay(((Number) marginBottom.getValue()).floatValue()));
		margins.setLeft(units.fromDisplay(((Number) marginInside.getValue()).floatValue()));
		margins.setRight(units.fromDisplay(((Number) marginOutside.getValue()).floatValue()));
		margins.setMirror(mirrorMargins.isSelected());
		working.setAllowLayering(allowLayering.isSelected());
		for (int i = 0; i < staffChecks.size() && i < staffCheckIndices.size(); i++) {
			final int staffIndex = staffCheckIndices.get(i);
			if (staffIndex >= 0 && staffIndex < staffVisible.length) {
				staffVisible[staffIndex] = staffChecks.get(i).isSelected();
			}
		}
		return true;
	}

	private void cancel() {
		ok = false;
		dispose();
	}

	public boolean showDialog() {
		pack();
		setLocationRelativeTo(getOwner());
		setVisible(true);
		return ok;
	}

	public PageSetup getPageSetup() {
		return working;
	}

	public boolean[] getStaffVisibility() {
		return staffVisible;
	}

	private final class FontTableModel extends AbstractTableModel {
		private static final long serialVersionUID = 1L;
		private final String[] columns = { "Name", "Size", "Typeface", "Style" };
		private final DecimalFormat numberFormat = new DecimalFormat("0.##", java.text.DecimalFormatSymbols.getInstance(Locale.ROOT));

		@Override
		public int getRowCount() {
			return FontStyle.values().length;
		}

		@Override
		public int getColumnCount() {
			return columns.length;
		}

		@Override
		public String getColumnName(final int column) {
			return columns[column];
		}

		@Override
		public Object getValueAt(final int rowIndex, final int columnIndex) {
			final FontStyle style = FontStyle.values()[rowIndex];
			final Font font = working.getFonts().getFont(style);
			return switch (columnIndex) {
			case 0 -> style.getLabel();
			case 1 -> numberFormat.format(font.getSize());
			case 2 -> font.getTypeface();
			case 3 -> {
				if (font.isBold() && font.isItalic()) {
					yield "Bold Italic";
				}
				if (font.isBold()) {
					yield "Bold";
				}
				yield font.isItalic() ? "Italic" : "Regular";
			}
			default -> "";
			};
		}

		@Override
		public boolean isCellEditable(final int rowIndex, final int columnIndex) {
			return false;
		}
	}

	private static final class FontEditDialog extends JDialog {
		private static final long serialVersionUID = 1L;
		private final JComboBox<String> typeface = new JComboBox<>(ScoreFonts.availableFamilies());
		private final JSpinner size;
		private final JCheckBox bold = new JCheckBox("Bold");
		private final JCheckBox italic = new JCheckBox("Italic");
		private final JTextField preview = new JTextField();
		private final FontStyle style;
		private final PageSetup working;
		private boolean ok;

		FontEditDialog(final Window parent, final PageSetup working, final FontStyle style, final Font font) {
			super(parent, "Modify " + style.getLabel(), ModalityType.APPLICATION_MODAL);
			this.working = working;
			this.style = style;
			size = DialogSupport.doubleSpinner(font.getSize() > 0 ? font.getSize() : style.getDefaultSize(), 1, 500, 0.5);
			typeface.setEditable(true);
			typeface.setSelectedItem(font.getTypeface() == null ? style.getDefaultTypeface() : font.getTypeface());
			bold.setSelected(font.isBold());
			italic.setSelected(font.isItalic());
			preview.setEditable(false);
			preview.setText("The quick brown fox jumps over the lazy dog 1234567890");
			preview.setPreferredSize(new Dimension(420, 50));
			final Runnable update = this::updatePreview;
			typeface.addActionListener(e -> update.run());
			size.addChangeListener(e -> update.run());
			bold.addActionListener(e -> update.run());
			italic.addActionListener(e -> update.run());
			update.run();

			final FormPanel form = new FormPanel();
			form.addRow("Typeface", typeface);
			form.addRow("Size (pt)", size);
			form.addWide(bold);
			form.addWide(italic);
			form.addWide(preview);
			final JButton okButton = new JButton("OK");
			okButton.addActionListener(e -> {
				ok = true;
				dispose();
			});
			final JButton cancelButton = new JButton("Cancel");
			cancelButton.addActionListener(e -> dispose());
			DialogSupport.bindEscapeToCancel(this, this::dispose);
			setLayout(new BorderLayout(0, 8));
			add(form, BorderLayout.CENTER);
			add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);
		}

		private void updatePreview() {
			final PageSetup temp = working.copy();
			final Font font = temp.getFonts().getFont(style);
			font.setTypeface((String) typeface.getSelectedItem());
			font.setSize(((Number) size.getValue()).floatValue());
			font.setBold(bold.isSelected());
			font.setItalic(italic.isSelected());
			final ScoreFonts fonts = new ScoreFonts(temp);
			preview.setFont(fonts.getFont(style, 1.0, fonts.getBaseZoom()));
		}

		boolean showDialog() {
			pack();
			setLocationRelativeTo(getOwner());
			setVisible(true);
			return ok;
		}

		String getTypeface() {
			return (String) typeface.getSelectedItem();
		}

		float getFontSize() {
			return ((Number) size.getValue()).floatValue();
		}

		boolean isBold() {
			return bold.isSelected();
		}

		boolean isItalic() {
			return italic.isSelected();
		}
	}

}
