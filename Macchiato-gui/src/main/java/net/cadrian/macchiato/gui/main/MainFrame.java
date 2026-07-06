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
package net.cadrian.macchiato.gui.main;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.ScoreEditor;
import net.cadrian.macchiato.gui.menu.FileActions;
import net.cadrian.macchiato.gui.menu.HelpActions;
import net.cadrian.macchiato.gui.menu.MainMenuBar;
import net.cadrian.macchiato.gui.menu.ToolsActions;
import net.cadrian.macchiato.gui.options.OptionsDialog;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.parser.NwcModelBuilder;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private static final Logger LOGGER = LoggerFactory.getLogger(MainFrame.class);

	private static final AtomicInteger NEW_FILE_COUNTER = new AtomicInteger();

	private final ApplicationContext context;
	private final JTabbedPane tabs;
	private final MainMenuBar menubar;

	private class FileActionsImpl implements FileActions {

		@Override
		public void newFile() {
			LOGGER.debug("new file");
			// TODO select template (for now, open a blank editor)
			final ScoreEditor scoreEditor = createEditor("Unsaved " + NEW_FILE_COUNTER.incrementAndGet(), null);
			LOGGER.debug("new file created: {}", scoreEditor.getName());
		}

		@Override
		public void openFile() {
			LOGGER.debug("open file");
			final JFileChooser fc = new JFileChooser();
			fc.setCurrentDirectory(context.getCurrentDirectory());
			fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
			fc.addChoosableFileFilter(new FileFilter() {

				@Override
				public String getDescription() {
					return "NoteWorthy Composer files (nwctxt only)";
				}

				@Override
				public boolean accept(final File f) {
					return f.isDirectory() || f.getName().toLowerCase().endsWith(".nwctxt");
				}
			});
			fc.setAcceptAllFileFilterUsed(true);
			final int ret = fc.showOpenDialog(MainFrame.this);
			if (ret == JFileChooser.APPROVE_OPTION) {
				final File file = fc.getSelectedFile();
				context.setCurrentDirectory(file.getParentFile());
				final String fileName = file.getName();
				LOGGER.debug("opening file: {}", fileName);

				try {
					final NwcModelBuilder converter = new NwcModelBuilder(file.getAbsolutePath());
					final Score score = converter.read();
					final ScoreEditor scoreEditor = createEditor(fileName, score);
					LOGGER.debug("file opened: {}", scoreEditor.getName());
				} catch (final IOException | RuntimeException e) {
					LOGGER.debug("could not open file", e);
					SwingUtilities.invokeLater(() -> {
						JOptionPane.showMessageDialog(
								null, "<html>Error opening file <b>" + file.getPath() + "</b>:<br/><br/><i>"
										+ e.getMessage() + "</i></html>",
								"Application Error", JOptionPane.ERROR_MESSAGE);
					});
				}
			} else {
				LOGGER.debug("cancelled");
			}
		}

		@Override
		public void saveFile() {
			LOGGER.debug("save file");
		}

		@Override
		public void saveFileAs() {
			LOGGER.debug("save file as");
		}

		@Override
		public void saveAllFiles() {
			LOGGER.debug("save all files");
		}

		@Override
		public void showFileInfo() {
			LOGGER.debug("show file info");
		}

		@Override
		public void showFileHistory() {
			LOGGER.debug("show file history");
		}

		@Override
		public void quitApplication() {
			closeApplication();
		}

	}

	private class ToolsActionsImpl implements ToolsActions {

		@Override
		public void showMuteList() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showTransposeStaff() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showOptions() {
			new OptionsDialog(MainFrame.this, context).setVisible(true);
		}

	}

	private class HelpActionsImpl implements HelpActions {

		@Override
		public void showHelp() {
			// TODO Auto-generated method stub

		}

		@Override
		public void showAbout() {
			// TODO Auto-generated method stub

		}

		@Override
		public void lookAndFeelChanged(final String className) {
			SwingUtilities.updateComponentTreeUI(MainFrame.this);
		}

	}

	public MainFrame(final ApplicationContext context) {
		super("Macchiato - Music Notation Editor");
		setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
		setLocationRelativeTo(null); // Center the frame on the screen
		setResizable(true);

		this.context = context;
		ThemeColor.initializeColors(context.getOptions());

		menubar = new MainMenuBar(context);
		setJMenuBar(menubar);

		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
		tabs.addChangeListener(e -> {
			final int idx = tabs.getSelectedIndex();
			if (idx >= 0) {
				final JPanel panel = (JPanel) tabs.getComponentAt(idx);
				final JScrollPane scroll = (JScrollPane) panel.getComponent(0);
				final ScoreEditor editor = (ScoreEditor) scroll.getViewport().getView();
				SwingUtilities.invokeLater(editor::requestFocusInWindow);
			}
		});

		setContentPane(tabs);

		context.setFileActions(new FileActionsImpl());
		context.setToolsActions(new ToolsActionsImpl());
		context.setHelpActions(new HelpActionsImpl());
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(final WindowEvent e) {
				closeApplication();
			}
		});

		setSize(1024, 768);
		setLocationRelativeTo(null); // Center the frame on the screen
	}

	private void closeApplication() {
		LOGGER.debug("Closing application");
		// TODO ask to save all unsaved files before closing
		dispose();
		System.exit(0);
	}

	private ScoreEditor createEditor(final String title, final Score score) {
		final ScoreEditor result = new ScoreEditor(title, context, menubar);

		result.lockCompute();

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane(result);
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		if (score != null) {
			new NoteEditorBuider(context, result).fillEditor(score);
		}

		addTab(title, noteEditorPanel);

		// Ensure focus after tab is selected and UI is updated
		SwingUtilities.invokeLater(result::requestFocusInWindow);

		result.unlockCompute();
		return result;
	}

	private void addTab(final String title, final JPanel noteEditorPanel) {
		tabs.addTab(title, noteEditorPanel);
		final JMenuItem item = new JMenuItem(title);
		item.addActionListener(e -> tabs.setSelectedIndex(tabs.indexOfComponent(noteEditorPanel)));

		final int index = tabs.indexOfComponent(noteEditorPanel);
		tabs.setTabComponentAt(index, new ButtonTabComponent(title, tabs, (i) -> {
			// TODO need to ask to save before closing (if modified)
			menubar.getWindowMenu().add(item);
			return true;
		}));
		tabs.setSelectedIndex(index);

		menubar.getWindowMenu().add(item);
	}

}
