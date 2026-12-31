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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;
import net.cadrian.macchiatogui.nwc.parser.NwctxtWriter;
import net.cadrian.macchiatogui.script.plugin.PluginSpecField;

public class UserObjectDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final ApplicationContext context;
	private final UserObject existing;
	private final String objectType;
	private final JComboBox<String> objectClass = new JComboBox<>();
	private final Map<PluginSpecField, JComponent> fields = new LinkedHashMap<>();
	private final List<PluginSpecField> preserveWidthFields = new ArrayList<>();
	private final PlacementPanel placementPanel = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
	private final VisibilityPanel visibilityPanel = new VisibilityPanel();

	public UserObjectDialog(final Window parent, final ApplicationContext context, final UserObject existing) {
		super(parent, "Custom Object — " + existing.getObjectType());
		this.context = context;
		this.existing = existing;
		objectType = existing.getObjectType();
		for (final UserObjectClass value : UserObjectClass.values()) {
			objectClass.addItem(value.getLabel());
		}
		objectClass.setSelectedItem(existing.getObjectClass().getLabel());

		final FormPanel form = new FormPanel();
		form.addRow("Object Type", new JTextField(objectType));
		form.addRow("Class", objectClass);
		boolean pluginPreserveWidth = false;
		for (final PluginSpecField field : context.getPluginRuntime().getSpec(existing)) {
			if (isPreserveWidthField(field)) {
				preserveWidthFields.add(field);
				final String raw = existing.getProperty(field.id());
				final String text = raw == null ? defaultText(field) : decode(raw);
				pluginPreserveWidth |= parseBool(text, field);
				continue;
			}
			final JComponent component = createComponent(field, existing);
			if (component != null) {
				fields.put(field, component);
				form.addRow(field.label(), component);
			}
		}
		addTab("Object", form);
		placementPanel.load(existing.getPosition(0), existing.isWide() || pluginPreserveWidth);
		addTab("Placement", placementPanel);
		visibilityPanel.load(existing);
		addTab("Visibility", visibilityPanel);
	}

	private JComponent createComponent(final PluginSpecField field, final UserObject object) {
		final String raw = object.getProperty(field.id());
		final String text = raw == null ? defaultText(field) : decode(raw);
		return switch (field.type()) {
		case "bool" -> {
			final JCheckBox box = new JCheckBox();
			box.setSelected(parseBool(text, field));
			yield box;
		}
		case "int" -> new JSpinner(new SpinnerNumberModel((int) parseNumber(text, field), (int) field.min(),
				(int) field.max(), Math.max(1, (int) field.step())));
		case "float" -> DialogSupport.doubleSpinner(parseNumber(text, field), field.min(), field.max(),
				field.step() <= 0 ? 0.1 : field.step());
		case "enum" -> {
			final JComboBox<String> combo = new JComboBox<>();
			for (final String item : field.list()) {
				combo.addItem(item);
			}
			if (!field.list().isEmpty()) {
				combo.setSelectedItem(field.list().contains(text) ? text : field.list().get(0));
			}
			yield combo;
		}
		default -> new JTextField(text == null ? "" : text, 24);
		};
	}

	private static String defaultText(final PluginSpecField field) {
		if (field.defaultValue() == null || field.defaultValue().isnil()) {
			return "";
		}
		return field.defaultValue().tojstring();
	}

	private static String decode(final String raw) {
		try {
			final NwctxtValue value = NwctxtValue.parse(raw);
			final String scalar = value.getScalarText();
			return scalar == null ? raw : scalar;
		} catch (final RuntimeException e) {
			return raw;
		}
	}

	private static boolean parseBool(final String text, final PluginSpecField field) {
		if (text == null) {
			return field.defaultValue() != null && field.defaultValue().optboolean(false);
		}
		return switch (text.trim().toLowerCase(Locale.ENGLISH)) {
		case "y", "yes", "true", "1" -> true;
		default -> false;
		};
	}

	private static double parseNumber(final String text, final PluginSpecField field) {
		try {
			return Double.parseDouble(text);
		} catch (final RuntimeException e) {
			return field.defaultValue() == null || field.defaultValue().isnil() ? 0
					: field.defaultValue().optdouble(0);
		}
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public UserObject getElement() {
		final UserObject result = existing == null ? new UserObject() : existing.copy();
		result.setObjectType(objectType);
		final UserObjectClass cls = UserObjectClass.of((String) objectClass.getSelectedItem());
		result.setObjectClass(cls == null ? UserObjectClass.STANDARD : cls);
		placementPanel.applyTo(result);
		visibilityPanel.applyTo(result);
		for (final PluginSpecField field : preserveWidthFields) {
			result.setProperty(field.id(), placementPanel.isPreserveWidth() ? "Y" : "N");
		}
		for (final Map.Entry<PluginSpecField, JComponent> entry : fields.entrySet()) {
			final PluginSpecField field = entry.getKey();
			final JComponent component = entry.getValue();
			result.setProperty(field.id(), encode(field, component));
		}
		return result;
	}

	private static boolean isPreserveWidthField(final PluginSpecField field) {
		if (!"bool".equals(field.type())) {
			return false;
		}
		if ("Width".equalsIgnoreCase(field.id()) || "PreserveWidth".equalsIgnoreCase(field.id())) {
			return true;
		}
		final String label = field.label();
		return label != null && label.replace("&", "").trim().equalsIgnoreCase("preserve width");
	}

	private static String encode(final PluginSpecField field, final JComponent component) {
		if (component instanceof final JCheckBox box) {
			return box.isSelected() ? "Y" : "N";
		}
		if (component instanceof final JSpinner spinner) {
			final double value = ((Number) spinner.getValue()).doubleValue();
			if ("int".equals(field.type())) {
				return Integer.toString((int) value);
			}
			return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
		}
		final String text;
		if (component instanceof final JComboBox<?> combo) {
			text = combo.getSelectedItem() == null ? "" : combo.getSelectedItem().toString();
		} else if (component instanceof final JTextField fieldComponent) {
			text = fieldComponent.getText();
		} else {
			return null;
		}
		if ("enum".equals(field.type())
				&& text.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.')) {
			return text;
		}
		return NwctxtWriter.encodeString(text);
	}

}
