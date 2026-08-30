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
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileFilter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.menu.FileActions;
import net.cadrian.macchiatogui.gui.menu.HelpActions;
import net.cadrian.macchiatogui.gui.menu.MainMenuBar;
import net.cadrian.macchiatogui.gui.menu.ToolBarActions;
import net.cadrian.macchiatogui.gui.menu.ToolsActions;
import net.cadrian.macchiatogui.gui.options.OptionsDialog;
import net.cadrian.macchiatogui.midi.player.Player;
import net.cadrian.macchiatogui.midi.player.ScorePlayer;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class MainFrame extends JFrame {

	private static final long serialVersionUID = 8333866962573842094L;

	private static final Logger LOGGER = LoggerFactory.getLogger(MainFrame.class);

	private static final AtomicInteger NEW_FILE_COUNTER = new AtomicInteger();

	private final ApplicationContext context;
	private final JToolBar tools;
	private final JTabbedPane tabs;
	private final MainMenuBar menubar;
	private final AtomicReference<ScoreEditor> currentEditor = new AtomicReference<>();

	private final ToggleIconButton muteStaff;
	private final ToggleIconButton viewerMode;
	private final ToggleIconButton layeringMode;
	private final PlayPauseButton playPauseButton;
	private final JButton stopButton;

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

	private class ToolBarActionsImpl implements ToolBarActions {

		@Override
		public void setMuteStaff(final boolean selected) {
			muteStaff.setSelected(selected);
		}

		@Override
		public boolean isMuteStaff() {
			return muteStaff.isSelected();
		}

		@Override
		public void setViewerMode(final boolean selected) {
			viewerMode.setSelected(selected);
		}

		@Override
		public boolean isViewerMode() {
			return viewerMode.isSelected();
		}

		@Override
		public void setLayeringMode(final boolean selected) {
			layeringMode.setSelected(selected);
		}

		@Override
		public boolean isLayeringMode() {
			return layeringMode.isSelected();
		}

	}

	private static class ToggleIconButton extends JToggleButton {
		private static final long serialVersionUID = 3512735392241410549L;

		ToggleIconButton(final String icon) {
			super(icon);

			setFocusPainted(false);
			setMargin(new Insets(2, 2, 2, 2));
		}

		@Override
		public Color getForeground() {
			return isSelected() ? ThemeColor.ACTIVE_STAFF.getColor() : ThemeColor.INACTIVE_STAFF.getColor();
		}
	}

	private static class PlayPauseButton extends JToggleButton {

		private static final long serialVersionUID = 40034776509451848L;

		private static final String SYMBOL_PLAY = "\u23F5"; // ⏵
		private static final String SYMBOL_PAUSE = "\u23F8"; // ⏸
		private static final String SYMBOL_STOP = "\u23F9"; // ⏹

		public enum State {
			STOPPED, PLAYING, PAUSED
		}

		private State currentState = State.STOPPED;
		private final JButton stopButton;
		private final ApplicationContext context;

		private ScorePlayer scorePlayer;
		private Player player;

		public PlayPauseButton(final ApplicationContext context) {
			super(SYMBOL_PLAY);

			this.context = context;

			stopButton = new JButton(SYMBOL_STOP);
			stopButton.setEnabled(false);

			setFont(new Font("Dialog", Font.PLAIN, 16));
			stopButton.setFont(new Font("Dialog", Font.PLAIN, 16));

			setFocusable(false);
			setFocusPainted(false);
			stopButton.setFocusable(false);

			addActionListener(e -> {
				switch (currentState) {
				case STOPPED:
				case PAUSED:
					setState(State.PLAYING);
					onPlay();
					break;

				case PLAYING:
					setState(State.PAUSED);
					onPause();
					break;
				}
			});

			stopButton.addActionListener(e -> {
				if (currentState != State.STOPPED) {
					setState(State.STOPPED);
					onStop();
				}
			});
		}

		/**
		 * Met à jour l'état UI (icône, sélection, état du bouton Stop).
		 */
		public void setState(final State newState) {
			currentState = newState;

			switch (newState) {
			case PLAYING:
				setSelected(true);
				setText(SYMBOL_PAUSE);
				setToolTipText("Pause");
				stopButton.setEnabled(true);
				break;

			case PAUSED:
				setSelected(true); // Says selected during pause
				setText(SYMBOL_PLAY);
				setToolTipText("Play");
				stopButton.setEnabled(true);
				break;

			case STOPPED:
				setSelected(false); // Unselected on stop
				setText(SYMBOL_PLAY);
				setToolTipText("Play");
				stopButton.setEnabled(false);
				break;
			}
		}

		public JButton getStopButton() {
			return stopButton;
		}

		private void onPlay() {
			if (scorePlayer == null) {
				return;
			}
			player = scorePlayer.getPlayer(context, stopButton::doClick);
			player.play();
		}

		private void onPause() {
			if (player != null) {
				player.pause();
			}
		}

		private void onStop() {
			if (player != null) {
				player.stop();
				player = null;
			}
		}

		public void setScore(final Score score) {
			if (player != null) {
				player.stop();
				player = null;
			}
			scorePlayer = score == null ? null : new ScorePlayer(score);
		}
	}

	/**
	 * Akin to JSeparator
	 */
	private static class ToolSeparator extends JComponent {
		private static final long serialVersionUID = 4406118386715527663L;

		private static final Dimension DIMENSION = new Dimension(5, 24);

		@Override
		protected void paintComponent(final Graphics g) {
			// FlatLAF uses "Separator.foreground" for standard lines
			g.setColor(UIManager.getColor("Separator.foreground"));
			// Draw centered vertically
			final int midX = getWidth() / 2;
			final int midY = getHeight() / 2;
			g.drawLine(midX, midY - 8, midX, midY + 8);
		}

		@Override
		public Dimension getPreferredSize() {
			return DIMENSION;
		}

		@Override
		public Dimension getMaximumSize() {
			return DIMENSION;
		}

		@Override
		public Dimension getMinimumSize() {
			return DIMENSION;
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

		final ToolBarActions toolBarActions = new ToolBarActionsImpl();
		context.setToolBarActions(toolBarActions);

		tools = new JToolBar();
		final ActionListener refreshEditorAction = e -> {
			final ScoreEditor editor = currentEditor.get();
			if (editor != null) { // should never be null, but...
				editor.refreshFromToolBar();
			}
		};
		viewerMode = new ToggleIconButton("\uD83D\uDC53");
		viewerMode.setToolTipText("Viewer Mode");
		viewerMode.setEnabled(false);
		viewerMode.addActionListener(refreshEditorAction);
		viewerMode.setFocusable(false);
		tools.add(viewerMode);
		layeringMode = new ToggleIconButton("\u21F6");
		layeringMode.setToolTipText("Allow Layering in Edit Mode");
		layeringMode.setEnabled(false);
		layeringMode.addActionListener(refreshEditorAction);
		layeringMode.setFocusable(false);
		tools.add(layeringMode);
		tools.add(new ToolSeparator());
		muteStaff = new ToggleIconButton("\uD83D\uDD07");
		muteStaff.setToolTipText("Mute Staff");
		muteStaff.setEnabled(false);
		muteStaff.addActionListener(refreshEditorAction);
		muteStaff.setFocusable(false);
		tools.add(muteStaff);

		tools.add(new ToolSeparator());

		playPauseButton = new PlayPauseButton(context);
		stopButton = playPauseButton.getStopButton();
		playPauseButton.setEnabled(false);
		tools.add(playPauseButton);
		tools.add(stopButton);

		tools.add(Box.createHorizontalGlue());
		tools.setFocusable(false);

		tabs = new JTabbedPane(SwingConstants.BOTTOM, JTabbedPane.SCROLL_TAB_LAYOUT);
		tabs.addChangeListener(e -> {
			final int idx = tabs.getSelectedIndex();
			if (idx >= 0) {
				final JPanel panel = (JPanel) tabs.getComponentAt(idx);
				final JScrollPane scroll = (JScrollPane) panel.getComponent(0);
				final ScoreEditor editor = (ScoreEditor) scroll.getViewport().getView();
				viewerMode.setEnabled(true);
				layeringMode.setEnabled(true);
				muteStaff.setEnabled(true);
				playPauseButton.setEnabled(true);
				playPauseButton.setScore(editor.getScore());
				currentEditor.set(editor);
				SwingUtilities.invokeLater(editor::refreshToolBar);
				SwingUtilities.invokeLater(editor::requestFocusInWindow);
			} else {
				viewerMode.setSelected(false);
				viewerMode.setEnabled(false);
				layeringMode.setSelected(false);
				layeringMode.setEnabled(false);
				muteStaff.setSelected(false);
				muteStaff.setEnabled(false);
				playPauseButton.setSelected(false);
				playPauseButton.setScore(null);
				playPauseButton.setEnabled(false);
				stopButton.setSelected(false);
				stopButton.setEnabled(false);
				currentEditor.set(null);
			}
		});

		final JPanel content = new JPanel(new BorderLayout());
		content.add(tools, BorderLayout.NORTH);
		content.add(tabs, BorderLayout.CENTER);

		setContentPane(content);

		context.setFileActions(new FileActionsImpl());
		context.setToolsActions(new ToolsActionsImpl());
		context.setHelpActions(new HelpActionsImpl());
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(final WindowEvent e) {
				closeApplication();
			}
		});

		setupKeyBindings();

		setSize(1024, 768);
		setLocationRelativeTo(null); // Center the frame on the screen
	}

	private void setupKeyBindings() {
		// 1. Get the RootPane (the top-level container)
		final JRootPane root = getRootPane();

		// 2. Define the InputMap (the "When")
		// WHEN_IN_FOCUSED_WINDOW ensures it catches the key as long as the frame is
		// active
		final InputMap inputMap = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);

		// 3. Define the ActionMap (the "What")
		final ActionMap actionMap = root.getActionMap();

		// 4. Map the key string to an action key
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggleViewerMode");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "playPauseScore");
		inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F6, 0), "stopScore");

		// 5. Assign the logic to the action key
		actionMap.put("toggleViewerMode", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				if (viewerMode.isEnabled()) {
					viewerMode.setSelected(!viewerMode.isSelected());
					final ScoreEditor editor = currentEditor.get();
					if (editor != null) { // should never be null, but...
						editor.refreshFromToolBar();
					}
				}
			}
		});
		actionMap.put("playPauseScore", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				if (playPauseButton.isEnabled()) {
					playPauseButton.doClick();
				}
			}
		});
		actionMap.put("stopScore", new AbstractAction() {
			@Override
			public void actionPerformed(final ActionEvent e) {
				if (stopButton.isEnabled()) {
					stopButton.doClick();
				}
			}
		});
	}

	private void closeApplication() {
		LOGGER.debug("Closing application");
		// TODO ask to save all unsaved files before closing
		dispose();
		System.exit(0);
	}

	private ScoreEditor createEditor(final String title, final Score score) {
		final ScoreEditor result = new ScoreEditor(title, score, context, menubar);

		result.lockCompute();

		final JPanel noteEditorPanel = new JPanel();
		noteEditorPanel.setLayout(new BorderLayout());
		final JScrollPane noteEditorScroll = new JScrollPane(result);
		noteEditorPanel.add(noteEditorScroll, BorderLayout.CENTER);

		addTab(title, noteEditorPanel);

		// Ensure tool bar is in sync with editor
		SwingUtilities.invokeLater(result::refreshToolBar);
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
