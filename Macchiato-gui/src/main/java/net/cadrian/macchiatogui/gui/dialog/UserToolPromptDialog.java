/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import net.cadrian.macchiatogui.script.tool.UserToolPromptHandler;

/**
 * Swing implementation of nwcut prompt/message dialogs for interactive user
 * tools.
 */
public final class UserToolPromptDialog implements UserToolPromptHandler {

	@Override
	public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
			final LuaValue defaultValue) {
		final String dt = datatype == null ? "*" : datatype;
		if (dt.startsWith("|")) {
			final List<String> values = new ArrayList<>();
			for (final String part : dt.substring(1).split("\\|")) {
				if (!part.isEmpty()) {
					values.add(part);
				}
			}
			final JComboBox<String> combo = new JComboBox<>(values.toArray(String[]::new));
			if (defaultValue != null && !defaultValue.isnil()) {
				combo.setSelectedItem(defaultValue.tojstring());
			}
			if (JOptionPane.showConfirmDialog(null, combo, message, JOptionPane.OK_CANCEL_OPTION,
					JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
				return LuaValue.NIL;
			}
			final Object selected = combo.getSelectedItem();
			return selected == null ? LuaValue.NIL : LuaValue.valueOf(selected.toString());
		}
		if ("&".equals(dt)) {
			final DefaultListModel<String> model = new DefaultListModel<>();
			if (listvals != null && listvals.istable()) {
				final LuaTable t = listvals.checktable();
				for (int i = 1; i <= t.length(); i++) {
					model.addElement(t.get(i).tojstring());
				}
			}
			final JList<String> list = new JList<>(model);
			list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
			if (defaultValue != null && defaultValue.istable()) {
				final LuaTable def = defaultValue.checktable();
				final List<Integer> indices = new ArrayList<>();
				for (int i = 1; i <= def.length(); i++) {
					for (int k = 0; k < model.size(); k++) {
						if (model.get(k).equals(def.get(i).tojstring())) {
							indices.add(k);
						}
					}
				}
				list.setSelectedIndices(indices.stream().mapToInt(Integer::intValue).toArray());
			}
			if (JOptionPane.showConfirmDialog(null, new JScrollPane(list), message,
					JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
				return LuaValue.NIL;
			}
			final LuaTable result = new LuaTable();
			int n = 1;
			for (final String s : list.getSelectedValuesList()) {
				result.set(n++, LuaValue.valueOf(s));
			}
			return result;
		}
		if ("_".equals(dt)) {
			final JTextArea area = new JTextArea(defaultValue == null || defaultValue.isnil() ? ""
					: defaultValue.tojstring(), 6, 30);
			if (JOptionPane.showConfirmDialog(null, new JScrollPane(area), message, JOptionPane.OK_CANCEL_OPTION,
					JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
				return LuaValue.NIL;
			}
			return LuaValue.valueOf(area.getText());
		}
		final String initial = defaultValue == null || defaultValue.isnil() ? "" : defaultValue.tojstring();
		final String answer = (String) JOptionPane.showInputDialog(null, message, "User Tool",
				JOptionPane.QUESTION_MESSAGE, null, null, initial);
		if (answer == null) {
			return LuaValue.NIL;
		}
		if (dt.startsWith("#")) {
			try {
				final boolean floating = dt.startsWith("#.#");
				final double value = Double.parseDouble(answer.trim());
				double min = Double.NEGATIVE_INFINITY;
				double max = Double.POSITIVE_INFINITY;
				final int open = dt.indexOf('[');
				final int close = dt.indexOf(']');
				if (open >= 0 && close > open) {
					final String[] parts = dt.substring(open + 1, close).split(",");
					if (parts.length >= 1 && !parts[0].isBlank()) {
						min = Double.parseDouble(parts[0].trim());
					}
					if (parts.length >= 2 && !parts[1].isBlank()) {
						max = Double.parseDouble(parts[1].trim());
					}
				}
				final double clamped = Math.max(min, Math.min(max, value));
				return floating ? LuaValue.valueOf(clamped) : LuaValue.valueOf((int) Math.round(clamped));
			} catch (final NumberFormatException e) {
				return LuaValue.NIL;
			}
		}
		if (dt.startsWith("@")) {
			return LuaValue.valueOf(answer.trim());
		}
		return LuaValue.valueOf(answer);
	}

	@Override
	public int msgbox(final String message, final String title) {
		JOptionPane.showMessageDialog(null, message, title == null ? "User Tool" : title,
				JOptionPane.INFORMATION_MESSAGE);
		return 0;
	}

	@Override
	public int askbox(final String message, final String title, final int flags) {
		final int result = JOptionPane.showOptionDialog(null, message, title == null ? "User Tool" : title,
				JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, new Object[] { "Yes", "No" },
				flags == 2 ? "No" : "Yes");
		if (result == JOptionPane.YES_OPTION) {
			return 1;
		}
		if (result == JOptionPane.NO_OPTION) {
			return 0;
		}
		return -1;
	}
}
