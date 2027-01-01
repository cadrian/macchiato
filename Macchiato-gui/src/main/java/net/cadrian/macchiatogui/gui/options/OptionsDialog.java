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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.dialog.DialogSupport;
import net.cadrian.macchiatogui.gui.main.MainFrame;

public class OptionsDialog extends JDialog {

	private static final long serialVersionUID = 3963369132814445760L;

	private static final Logger LOGGER = LoggerFactory.getLogger(OptionsDialog.class);

	public OptionsDialog(final MainFrame parent, final ApplicationContext context) {
		super(parent, "Options", true);
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		final ColorOptionsPanel colorOptionsPanel = new ColorOptionsPanel(context);
		final EditorOptionsPanel editorOptionsPanel = new EditorOptionsPanel(context);
		final FileOptionsPanel fileOptionsPanel = new FileOptionsPanel(context);
		final FoldersOptionsPanel foldersOptionsPanel = new FoldersOptionsPanel(context);
		final ImportOptionsPanel importOptionsPanel = new ImportOptionsPanel(context);
		final MidiOptionsPanel midiOptionsPanel = new MidiOptionsPanel(context);
		final RecordOptionsPanel recordOptionsPanel = new RecordOptionsPanel(context);

		colorOptionsPanel.load();
		editorOptionsPanel.load();
		fileOptionsPanel.load();
		foldersOptionsPanel.load();
		importOptionsPanel.load();
		midiOptionsPanel.load();
		recordOptionsPanel.load();

		final JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Color", colorOptionsPanel);
		tabs.addTab("Editor", editorOptionsPanel);
		tabs.addTab("File", fileOptionsPanel);
		tabs.addTab("Folders", foldersOptionsPanel);
		tabs.addTab("Import", importOptionsPanel);
		tabs.addTab("Midi", midiOptionsPanel);
		tabs.addTab("Record", recordOptionsPanel);

		setLayout(new BorderLayout());

		add(tabs, BorderLayout.CENTER);

		final JButton okButton = new JButton("OK");
		okButton.addActionListener(e -> {
			final Path previousSongFilesFolder = context.getOptions().getSongFilesFolder();
			try {
				colorOptionsPanel.save();
				editorOptionsPanel.save();
				fileOptionsPanel.save();
				foldersOptionsPanel.save();
				importOptionsPanel.save();
				midiOptionsPanel.save();
				recordOptionsPanel.save();
				context.getOptions().save();
				applySongFilesFolder(context, previousSongFilesFolder);
				context.getMidiPortManager().applyPolicy();
				context.reloadInstrumentLibrary();
			} catch (final IOException ex) {
				LOGGER.error("Error saving options", ex);
				JOptionPane.showMessageDialog(this, "Error saving options: " + ex.getMessage(), "Error",
						JOptionPane.ERROR_MESSAGE);
			} finally {
				dispose();
			}
		});
		final JButton cancelButton = new JButton("Cancel");
		final Runnable cancelAction = () -> {
			try {
				colorOptionsPanel.cancel();
				editorOptionsPanel.cancel();
				fileOptionsPanel.cancel();
				foldersOptionsPanel.cancel();
				importOptionsPanel.cancel();
				midiOptionsPanel.cancel();
				recordOptionsPanel.cancel();
				context.getOptions().reload();
			} catch (final IOException ex) {
				LOGGER.error("Error reloading options", ex);
				JOptionPane.showMessageDialog(this, "Error reloading options: " + ex.getMessage(), "Error",
						JOptionPane.ERROR_MESSAGE);
			} finally {
				dispose();
			}
		};
		cancelButton.addActionListener(e -> cancelAction.run());
		DialogSupport.bindEscapeToCancel(this, cancelAction);

		add(DialogSupport.createButtonBar(okButton, cancelButton), BorderLayout.SOUTH);

		pack();
		setMinimumSize(getSize());
		setSize(Math.max(getWidth(), 720), Math.max(getHeight(), 500));
		setLocationRelativeTo(parent);
	}

	private static void applySongFilesFolder(final ApplicationContext context, final Path previousSongFilesFolder) {
		final Path songFilesFolder = context.getOptions().getSongFilesFolder();
		if (!songFilesFolder.equals(previousSongFilesFolder) && Files.isDirectory(songFilesFolder)) {
			context.setCurrentDirectory(songFilesFolder.toFile());
		}
	}

}
