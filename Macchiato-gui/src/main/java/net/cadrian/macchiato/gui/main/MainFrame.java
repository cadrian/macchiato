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
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.BarEditor;
import net.cadrian.macchiato.gui.editor.NoteEditor;
import net.cadrian.macchiato.gui.editor.StaffEditor;
import net.cadrian.macchiato.gui.editor.element.BarNote;
import net.cadrian.macchiato.gui.menu.FileActions;
import net.cadrian.macchiato.gui.menu.MainMenuBar;
import net.cadrian.macchiato.nwc.model.Score;
import net.cadrian.macchiato.nwc.model.Staff;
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
			final NoteEditor noteEditor = createEditor("Unsaved " + NEW_FILE_COUNTER.incrementAndGet(), null);
			LOGGER.debug("new file created: {}", noteEditor.getName());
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
					final NoteEditor noteEditor = createEditor(fileName, score);
					LOGGER.debug("file opened: {}", noteEditor.getName());
				} catch (final IOException e) {
					LOGGER.debug("could not open file");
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

	}

	public MainFrame(final ApplicationContext context) {
		super("Macchiato - Music Notation Editor");
		setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		setLocationRelativeTo(null); // Center the frame on the screen
		setResizable(true);

		this.context = context;

		menubar = new MainMenuBar(context);
		setJMenuBar(menubar);

		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
		setContentPane(tabs);

		context.setFileActions(new FileActionsImpl());

		openExample();
		setSize(800, 600);
	}

	private NoteEditor createEditor(final String title, final Score score) {
		final NoteEditor noteEditor = new NoteEditor(title, context, menubar);

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane(noteEditor);
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		if (score != null) {
			fillEditor(noteEditor, score);
		}

		noteEditor.requestFocusInWindow();

		addTab(title, noteEditorPanel);

		return noteEditor;
	}

	private void fillEditor(NoteEditor noteEditor, Score score) {
		int ns = score.getStaffCount();
		for (int s = 0; s < ns; s++) {
			final Staff staff = score.getStaff(s);
			final StaffEditor staffEditor = noteEditor.addStaff();
			//int nb = staff.getBarCount();
			//for(int b=0;b<nb;b++) {
			//	noteEditor.addBar();
			//}
		}
	}

	private void openExample() {
		final String title = "example";

		final NoteEditor noteEditor = createEditor(title, null);

		// TODO this is an example, remove it later

		final StaffEditor staff1 = noteEditor.addStaff();
		final StaffEditor staff2 = noteEditor.addStaff();
		final StaffEditor staff3 = noteEditor.addStaff();

		noteEditor.setFocusedStaff(staff1); // Set the focused staff in the note editor
		for (int i = 0; i < 32; i++) {
			staff1.addBar();
			staff2.addBar();
			staff3.addBar();
		}

		for (int i = 0; i < 32; i++) {
			final BarEditor bar = staff1.getBar(i);

			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
			bar.addElement(new BarNote(context));
		}

		// end of example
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
