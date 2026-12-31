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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;

class FoldersOptionsPanel extends AbstractOptionsPanel {

	private static final long serialVersionUID = 3481291494365059200L;

	private final JTextField instrumentTreeFolder = new JTextField(32);
	private final JTextField pluginsFolder = new JTextField(32);

	FoldersOptionsPanel(final ApplicationContext context) {
		super(context);
		setLayout(new GridBagLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);
		gbc.gridx = 0;
		gbc.gridy = 0;
		add(new JLabel("Instrument Tree Folder:"), gbc);
		gbc.gridx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		add(instrumentTreeFolder, gbc);
		final JButton browse = new JButton("Browse…");
		browse.addActionListener(e -> chooseFolder());
		gbc.gridx = 2;
		gbc.weightx = 0.0;
		add(browse, gbc);

		gbc.gridx = 0;
		gbc.gridy = 1;
		gbc.gridwidth = 1;
		add(new JLabel("Plugins Folder:"), gbc);
		gbc.gridx = 1;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		gbc.weightx = 1.0;
		add(pluginsFolder, gbc);
		final JButton browsePlugins = new JButton("Browse…");
		browsePlugins.addActionListener(e -> chooseFolder(pluginsFolder, context.getOptions().getPluginFolders().isEmpty()
				? context.getOptions().getInstrumentTreeFolder()
				: context.getOptions().getPluginFolders().get(0)));
		gbc.gridx = 2;
		gbc.weightx = 0.0;
		add(browsePlugins, gbc);

		final JPanel filler = new JPanel();
		gbc.gridx = 0;
		gbc.gridy = 2;
		gbc.gridwidth = 3;
		gbc.weighty = 1.0;
		gbc.fill = GridBagConstraints.BOTH;
		add(filler, gbc);
	}

	private void chooseFolder() {
		chooseFolder(instrumentTreeFolder, context.getOptions().getInstrumentTreeFolder());
	}

	private void chooseFolder(final JTextField targetField, final Path initial) {
		final JFileChooser chooser = new JFileChooser();
		chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		chooser.setSelectedFile(initial.toFile());
		if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			targetField.setText(chooser.getSelectedFile().getAbsolutePath());
		}
	}

	@Override
	protected void loadOptions(final ApplicationOptions options) {
		instrumentTreeFolder.setText(options.getInstrumentTreeFolder().toString());
		final List<Path> pluginFolders = options.getPluginFolders();
		pluginsFolder.setText(pluginFolders.isEmpty() ? "" : pluginFolders.get(0).toString());
		addOptionSaver(target -> {
			target.setInstrumentTreeFolder(instrumentTreeFolder.getText());
			final String pluginText = pluginsFolder.getText().trim();
			if (pluginText.isEmpty()) {
				target.setPluginFolders(List.of());
			} else {
				try {
					target.setPluginFolders(List.of(Path.of(pluginText)));
				} catch (final InvalidPathException e) {
					// keep previous folder on invalid path
				}
			}
		});
	}

}
