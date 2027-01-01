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
	private static final int FIELD_COLUMNS = 32;

	private final JTextField songFilesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField midiFilesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField templatesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField backupFilesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField configFilesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField autoSaveRecoveryFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField instrumentTreesFolder = new JTextField(FIELD_COLUMNS);
	private final JTextField objectPluginsFolder = new JTextField(FIELD_COLUMNS);

	FoldersOptionsPanel(final ApplicationContext context) {
		super(context);
		setLayout(new GridBagLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		final GridBagConstraints gbc = new GridBagConstraints();
		gbc.anchor = GridBagConstraints.WEST;
		gbc.insets = new Insets(4, 4, 4, 8);
		int row = 0;
		addFolderRow(gbc, row++, "Song Files:", songFilesFolder);
		addFolderRow(gbc, row++, "Midi Files:", midiFilesFolder);
		addFolderRow(gbc, row++, "Templates:", templatesFolder);
		addFolderRow(gbc, row++, "Backup Files:", backupFilesFolder);
		addFolderRow(gbc, row++, "Config Files:", configFilesFolder);
		addFolderRow(gbc, row++, "Auto Save/Recovery:", autoSaveRecoveryFolder);
		addFolderRow(gbc, row++, "Instrument Trees:", instrumentTreesFolder);
		addFolderRow(gbc, row++, "Object Plugins:", objectPluginsFolder);

		final JPanel filler = new JPanel();
		gbc.gridx = 0;
		gbc.gridy = row;
		gbc.gridwidth = 3;
		gbc.weightx = 0.0;
		gbc.weighty = 1.0;
		gbc.fill = GridBagConstraints.BOTH;
		add(filler, gbc);
	}

	private void addFolderRow(final GridBagConstraints gbc, final int row, final String label,
			final JTextField field) {
		gbc.gridx = 0;
		gbc.gridy = row;
		gbc.gridwidth = 1;
		gbc.weightx = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		add(new JLabel(label), gbc);

		gbc.gridx = 1;
		gbc.weightx = 1.0;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		add(field, gbc);

		final JButton browse = new JButton("Browse…");
		browse.addActionListener(e -> chooseFolder(field));
		gbc.gridx = 2;
		gbc.weightx = 0.0;
		gbc.fill = GridBagConstraints.NONE;
		add(browse, gbc);
	}

	private void chooseFolder(final JTextField targetField) {
		final JFileChooser chooser = new JFileChooser();
		chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
		final String text = targetField.getText().trim();
		if (!text.isEmpty()) {
			try {
				chooser.setSelectedFile(Path.of(text).toFile());
			} catch (final InvalidPathException e) {
				// start from the chooser default when the field contains an invalid path
			}
		}
		if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			targetField.setText(chooser.getSelectedFile().getAbsolutePath());
		}
	}

	@Override
	protected void loadOptions(final ApplicationOptions options) {
		songFilesFolder.setText(options.getSongFilesFolder().toString());
		midiFilesFolder.setText(options.getMidiFilesFolder().toString());
		templatesFolder.setText(options.getTemplatesFolder().toString());
		backupFilesFolder.setText(options.getBackupFilesFolder().toString());
		configFilesFolder.setText(options.getConfigFilesFolder().toString());
		autoSaveRecoveryFolder.setText(options.getAutoSaveRecoveryFolder().toString());
		instrumentTreesFolder.setText(options.getInstrumentTreeFolder().toString());
		final List<Path> pluginFolders = options.getPluginFolders();
		objectPluginsFolder.setText(pluginFolders.isEmpty()
				? ApplicationOptions.getDefaultPluginFolder().toString()
				: pluginFolders.get(0).toString());
		addOptionSaver(target -> {
			target.setSongFilesFolder(songFilesFolder.getText());
			target.setMidiFilesFolder(midiFilesFolder.getText());
			target.setTemplatesFolder(templatesFolder.getText());
			target.setBackupFilesFolder(backupFilesFolder.getText());
			target.setConfigFilesFolder(configFilesFolder.getText());
			target.setAutoSaveRecoveryFolder(autoSaveRecoveryFolder.getText());
			target.setInstrumentTreeFolder(instrumentTreesFolder.getText());
			final String pluginText = objectPluginsFolder.getText().trim();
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
