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
package net.cadrian.macchiatogui.gui.options;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;

class EditorOptionsPanel extends AbstractOptionsPanel {

	private static final long serialVersionUID = 884404289002538221L;

	private final JCheckBox customExpressionAnchor = new JCheckBox("My Expression Anchor");
	private final JSpinner expressionAnchorSize = new JSpinner(new SpinnerNumberModel(1.0, 0.25, 4.0, 0.05));
	private final JSpinner objectAnchorSize = new JSpinner(new SpinnerNumberModel(1.0, 0.25, 4.0, 0.05));
	private final JSpinner pluginTimeout = new JSpinner(new SpinnerNumberModel(
			ApplicationOptions.DEFAULT_PLUGIN_TIMEOUT_MS, 1, 600000, 100));

	EditorOptionsPanel(final ApplicationContext context) {
		super(context);
		setLayout(new GridBagLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.gridwidth = 2;
		add(customExpressionAnchor, gbc);
		gbc.gridwidth = 1;
		gbc.gridy = 1;
		add(new JLabel("Size:"), gbc);
		gbc.gridx = 1;
		add(expressionAnchorSize, gbc);
		gbc.gridx = 0;
		gbc.gridy = 2;
		add(new JLabel("Object Anchor Size:"), gbc);
		gbc.gridx = 1;
		add(objectAnchorSize, gbc);
		gbc.gridx = 0;
		gbc.gridy = 3;
		add(new JLabel("User Object Timeout (ms):"), gbc);
		gbc.gridx = 1;
		add(pluginTimeout, gbc);
		gbc.gridx = 0;
		gbc.gridy = 4;
		gbc.gridwidth = 2;
		gbc.weighty = 1.0;
		add(new JLabel(), gbc);
	}

	@Override
	protected void loadOptions(final ApplicationOptions options) {
		customExpressionAnchor.setSelected(options.isCustomExpressionAnchor());
		expressionAnchorSize.setValue(options.getExpressionAnchorSize());
		objectAnchorSize.setValue(options.getObjectAnchorSize());
		pluginTimeout.setValue(options.getPluginTimeoutMs());
		addOptionSaver(target -> {
			target.setCustomExpressionAnchor(customExpressionAnchor.isSelected());
			target.setExpressionAnchorSize(((Number) expressionAnchorSize.getValue()).doubleValue());
			target.setObjectAnchorSize(((Number) objectAnchorSize.getValue()).doubleValue());
			target.setPluginTimeoutMs(((Number) pluginTimeout.getValue()).intValue());
		});
	}

}
