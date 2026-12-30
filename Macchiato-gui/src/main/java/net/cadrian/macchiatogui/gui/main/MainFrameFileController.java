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
package net.cadrian.macchiatogui.gui.main;

import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.FileHistory;
import net.cadrian.macchiatogui.gui.dialog.FileHistoryDialog;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.ScoreReminderViewport;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreReader;
import net.cadrian.macchiatogui.nwc.mgz.MgzScoreWriter;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

/**
 * Owns the main frame's file and tab lifecycle: new/open/save/save-as/history,
 * per-editor paths and import flags, tab content creation/selection/title, and
 * close prompts.
 */
final class MainFrameFileController {

	private static final Logger LOGGER = LoggerFactory.getLogger(MainFrameFileController.class);
	private static final AtomicInteger NEW_FILE_COUNTER = new AtomicInteger();

	private final MainFrame frame;
	private final ApplicationContext context;
	private final NoteDurationButtons noteDurationButtons;
	private final NoteAccidentalButtons noteAccidentalButtons;
	private final JTabbedPane tabs;
	private final FileHistory fileHistory;
	private final AtomicReference<ScoreEditor> currentEditor = new AtomicReference<>();
	private final List<ScoreEditor> editors = new ArrayList<>();
	private final Map<ScoreEditor, Path> editorPaths = new HashMap<>();
	private final Set<ScoreEditor> nwctxtImports = new HashSet<>();

	MainFrameFileController(final MainFrame frame, final ApplicationContext context,
			final NoteDurationButtons noteDurationButtons, final NoteAccidentalButtons noteAccidentalButtons) {
		this.frame = frame;
		this.context = context;
		this.noteDurationButtons = noteDurationButtons;
		this.noteAccidentalButtons = noteAccidentalButtons;
		fileHistory = FileHistory.load(context.getOptions());
		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
	}

	JTabbedPane getTabs() {
		return tabs;
	}

	ScoreEditor getCurrentEditor() {
		return currentEditor.get();
	}

	void setCurrentEditor(final ScoreEditor editor) {
		currentEditor.set(editor);
	}

	void newFile() {
		final ScoreEditor scoreEditor = createEditor("Unsaved " + NEW_FILE_COUNTER.incrementAndGet(), null);
		LOGGER.debug("new file created: {}", scoreEditor.getName());
	}

	void openFileDialog() {
		LOGGER.debug("open file");
		final JFileChooser fc = new JFileChooser();
		fc.setCurrentDirectory(context.getCurrentDirectory());
		fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
		final FileNameExtensionFilter mgz = new FileNameExtensionFilter("Macchiato-gui files", "mgz");
		final FileNameExtensionFilter nwctxt = new FileNameExtensionFilter("NoteWorthy Composer files (import)",
				"nwctxt");
		fc.addChoosableFileFilter(mgz);
		fc.addChoosableFileFilter(nwctxt);
		fc.setFileFilter(mgz);
		fc.setAcceptAllFileFilterUsed(true);
		final int ret = fc.showOpenDialog(frame);
		if (ret == JFileChooser.APPROVE_OPTION) {
			openFile(fc.getSelectedFile());
		} else {
			LOGGER.debug("cancelled");
		}
	}

	private void openFile(final File file) {
		final File parent = file.getParentFile();
		if (parent != null && parent.isDirectory()) {
			context.setCurrentDirectory(parent);
		}
		final String fileName = file.getName();
		LOGGER.debug("opening file: {}", fileName);

		try {
			if (fileName.toLowerCase().endsWith(".mgz")) {
				final MgzScoreReader.Result result = new MgzScoreReader().read(file.toPath());
				final ScoreEditor scoreEditor = createEditor(fileName, result.score(), file.toPath(), false);
				scoreEditor.restoreUiState(result.uiState());
				LOGGER.debug("file opened: {}", scoreEditor.getName());
			} else {
				final NwcModelBuilder converter = new NwcModelBuilder(file.getAbsolutePath());
				final Score score = converter.read();
				final ScoreEditor scoreEditor = createEditor(fileName, score, file.toPath(), true);
				LOGGER.debug("file imported: {}", scoreEditor.getName());
			}
			rememberFile(file.toPath());
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("could not open file", e);
			SwingUtilities.invokeLater(() -> {
				JOptionPane.showMessageDialog(
						null, "<html>Error opening file <b>" + file.getPath() + "</b>:<br/><br/><i>"
								+ e.getMessage() + "</i></html>",
						"Application Error", JOptionPane.ERROR_MESSAGE);
			});
		}
	}

	void showFileHistory() {
		final FileHistoryDialog dialog = new FileHistoryDialog(frame, fileHistory, this::saveFileHistory);
		dialog.showDialog().ifPresent(this::openHistoryFile);
	}

	private void openHistoryFile(final Path path) {
		final File file = path.toFile();
		if (!file.isFile()) {
			JOptionPane.showMessageDialog(frame,
					"<html>File not found: <b>" + path + "</b></html>", "Application Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		openFile(file);
	}

	private void rememberFile(final Path path) {
		if (fileHistory.add(path)) {
			saveFileHistory();
		}
	}

	private void saveFileHistory() {
		fileHistory.save(context.getOptions());
	}

	private ScoreEditor createEditor(final String title, final Score score) {
		return createEditor(title, score, null, false);
	}

	private ScoreEditor createEditor(final String title, final Score score, final Path path, final boolean fromNwctxt) {
		final MainMenuBar menubar = (MainMenuBar) frame.getJMenuBar();
		final ScoreEditor result = new ScoreEditor(title, score, context, menubar, noteDurationButtons,
				noteAccidentalButtons);
		result.setSourcePath(path);
		result.addSelectionListener(() -> frame.refreshEditorControls(result));

		result.lockCompute();

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane();
		noteEditorScroll.setViewport(new ScoreReminderViewport());
		noteEditorScroll.getViewport().setScrollMode(JViewport.BACKINGSTORE_SCROLL_MODE);
		noteEditorScroll.setViewportView(result);
		noteEditorScroll.setColumnHeaderView(result.getBarsHeader());
		noteEditorScroll.setRowHeaderView(result.getStavesHeader());
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		disableScrollPaneKeyboardNavigation(noteEditorScroll);

		editors.add(result);
		if (path != null) {
			editorPaths.put(result, path);
		}
		if (fromNwctxt) {
			nwctxtImports.add(result);
		}
		addTab(result, noteEditorPanel);

		// Ensure tool bar is in sync with editor
		SwingUtilities.invokeLater(result::refreshToolBar);
		// Ensure focus after tab is selected and UI is updated
		SwingUtilities.invokeLater(result::requestFocusInWindow);

		result.unlockCompute();
		warmUp(result);
		return result;
	}

	private void warmUp(final ScoreEditor editor) {
		final Thread warm = new Thread(editor::warmUpLayout, "macchiato-layout-warmup");
		warm.setDaemon(true);
		warm.start();
	}

	private static void disableScrollPaneKeyboardNavigation(final JScrollPane scrollPane) {
		final javax.swing.InputMap inputMap = scrollPane.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);

		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "none");

		// Optional: disable PageUp / PageDown / Home / End scrolling as well
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), "none");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_END, 0), "none");
	}

	void saveEditor(final ScoreEditor editor) {
		final Path path = editorPaths.get(editor);
		if (path == null || nwctxtImports.contains(editor)) {
			saveEditorAs(editor);
			return;
		}
		try {
			writeMgz(editor, path);
		} catch (final IOException e) {
			LOGGER.debug("could not save file", e);
			JOptionPane.showMessageDialog(frame,
					"<html>Error saving file <b>" + path + "</b>:<br/><br/><i>" + e.getMessage() + "</i></html>",
					"Application Error", JOptionPane.ERROR_MESSAGE);
		}
	}

	void saveEditorAs(final ScoreEditor editor) {
		final JFileChooser fc = new JFileChooser();
		fc.setCurrentDirectory(context.getCurrentDirectory());
		fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
		fc.addChoosableFileFilter(new FileNameExtensionFilter("Macchiato-gui files", "mgz"));
		fc.setAcceptAllFileFilterUsed(false);
		if (fc.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		final Path path = normalizedSavePath(fc.getSelectedFile());
		context.setCurrentDirectory(path.getParent().toFile());
		try {
			writeMgz(editor, path);
			editorPaths.put(editor, path);
			nwctxtImports.remove(editor);
			editor.setName(path.getFileName().toString());
			editor.setSourcePath(path);
			updateTabTitle(editor);
		} catch (final IOException | RuntimeException e) {
			LOGGER.debug("could not save file as", e);
			JOptionPane.showMessageDialog(frame,
					"<html>Error saving file <b>" + path + "</b>:<br/><br/><i>" + e.getMessage() + "</i></html>",
					"Application Error", JOptionPane.ERROR_MESSAGE);
		}
	}

	static Path normalizedSavePath(final File selected) {
		return selected.getName().toLowerCase().endsWith(".mgz")
				? selected.toPath()
				: selected.toPath().resolveSibling(selected.getName() + ".mgz");
	}

	void saveAllEditors() {
		for (final ScoreEditor editor : List.copyOf(editors)) {
			saveEditor(editor);
		}
	}

	private void writeMgz(final ScoreEditor editor, final Path path) throws IOException {
		new MgzScoreWriter().write(editor.getScore(), editor.snapshotUiState(), path);
		editor.markClean();
		rememberFile(path);
	}

	private void updateTabTitle(final ScoreEditor editor) {
		for (int i = 0; i < tabs.getTabCount(); i++) {
			final JPanel panel = (JPanel) tabs.getComponentAt(i);
			final JScrollPane scroll = (JScrollPane) panel.getComponent(0);
			if (scroll.getViewport().getView() == editor) {
				tabs.setTitleAt(i, editor.getName());
				return;
			}
		}
	}

	boolean discardAllEditors() {
		for (final ScoreEditor editor : List.copyOf(editors)) {
			if (!discardEditor(editor)) {
				return false;
			}
		}
		return true;
	}

	private boolean discardEditor(final ScoreEditor editor) {
		if (!editor.isDirty()) {
			return true;
		}
		final int choice = JOptionPane.showOptionDialog(frame,
				"Save the changes to \"" + editor.getName() + "\" before closing?", "Unsaved changes",
				JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE, null,
				new String[] { "Save", "Don't Save", "Cancel" }, "Save");
		return switch (choice) {
			case JOptionPane.YES_OPTION -> {
				saveEditor(editor);
				yield true;
			}
			case JOptionPane.NO_OPTION -> true;
			default -> false;
		};
	}

	private void addTab(final ScoreEditor editor, final JPanel noteEditorPanel) {
		tabs.addTab(editor.getName(), noteEditorPanel);
		final JMenuItem item = new JMenuItem(editor.getName());
		item.addActionListener(e -> tabs.setSelectedIndex(tabs.indexOfComponent(noteEditorPanel)));

		final int index = tabs.indexOfComponent(noteEditorPanel);
		tabs.setTabComponentAt(index, new ButtonTabComponent(editor, tabs, (i) -> {
			if (!discardEditor(editor)) {
				return false;
			}
			editors.remove(editor);
			final MainMenuBar menubar = (MainMenuBar) frame.getJMenuBar();
			menubar.getWindowMenu().remove(item);
			return true;
		}));
		tabs.setSelectedIndex(index);

		final MainMenuBar menubar = (MainMenuBar) frame.getJMenuBar();
		menubar.getWindowMenu().add(item);
	}

}
